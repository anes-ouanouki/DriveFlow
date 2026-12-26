package flow;

import java.sql.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;

final class Store {
    record User(long id,String name,String role) {
        boolean manager(){return role.equals("admin") || role.equals("manager");}
        boolean mechanic(){return role.equals("mechanic");}
    }
    static class Row extends LinkedHashMap<String,Object> {
        String s(String key){return Objects.toString(get(key),"");}
        long id(){return ((Number)get("id")).longValue();}
        double n(String key){return ((Number)get(key)).doubleValue();}
    }
    interface Work<T> { T run(Connection db) throws Exception; }

    static Connection open(String name,String secret) throws SQLException {
        String url=System.getenv().getOrDefault("DRIVE_URL","jdbc:postgresql://localhost:5432/driveflow");
        Properties config=new Properties();
        config.setProperty("user",name);
        config.setProperty("password",secret);
        config.setProperty("connectTimeout","6");
        config.setProperty("socketTimeout","25");
        config.setProperty("options","-c search_path=drive,pg_catalog -c TimeZone=Africa/Algiers");
        Connection db=DriverManager.getConnection(url,config);
        db.setAutoCommit(false);
        return db;
    }
    static List<Row> query(Connection db,String sql,Object... values) throws SQLException {
        try(var statement=db.prepareStatement(sql)){
            for(int i=0;i<values.length;i++) statement.setObject(i+1,values[i]);
            if(!statement.execute()) return List.of();
            try(var rs=statement.getResultSet()){
                List<Row> rows=new ArrayList<>();
                var meta=rs.getMetaData();
                while(rs.next()){
                    Row row=new Row();
                    for(int i=1;i<=meta.getColumnCount();i++){
                        Object value=rs.getObject(i);
                        if(value instanceof Timestamp t) value=t.toInstant().atZone(ZoneId.of("Africa/Algiers")).toLocalDateTime();
                        row.put(meta.getColumnLabel(i),value);
                    }
                    rows.add(row);
                }
                return rows;
            }
        }
    }
    private final String username,secret;
    final User user;
    Store(String name,String password) throws SQLException {
        if(!name.matches("[a-z][a-z0-9_]{1,30}")) throw new SQLException("LOGIN","28000");
        username="df_"+name;
        secret=password;
        try(var connection=open(username,secret)){
            var rows=query(connection,"select * from login(?)",secret);
            if(rows.isEmpty()) throw new SQLException("LOGIN","28000");
            Row row=rows.getFirst();
            user=new User((long)row.get("emp"),row.s("person"),row.s("permission"));
        }
    }
    <T> T run(Work<T> work) throws Exception {
        try(var db=open(username,secret)){
            try{
                if(!Objects.equals(query(db,"select staff()").getFirst().get("staff"),user.id()))
                    throw new SQLException("DENIED","42501");
                T result=work.run(db);
                db.commit();
                return result;
            } catch(Exception ex){
                db.rollback();
                throw ex;
            }
        }
    }
    static final String[] PAGES={"Business overview","Reservations","Fleet","Customers","Reports","Finance","Maintenance","Insurance","Staff"};
    List<Row> page(Connection db,int page) throws SQLException {
        return switch(page){
            case 1 -> query(db,"select * from bookings order by starts desc");
            case 2 -> query(db,user.mechanic()?"select * from workshop order by id":"select * from fleet order by id");
            case 3 -> query(db,"select c.*,case when archived then 'Archived' when blocked_at is not null then 'Blocked' else 'Ready' end status from customers c order by id desc");
            case 5 -> query(db,"select b.id,b.contract,b.customer_id,b.customer,b.model,b.plate,t.total,b.status,p.method,p.paid from bookings b join balances t on t.id=b.contract left join payments p on p.contract_id=b.contract and p.status='Success' order by b.returned desc");
            case 6 -> user.mechanic()?query(db,"select * from assigned_jobs where mechanic_id=? order by starts desc",user.id()):
                query(db,"select j.*,m.cost from jobs j join maintenance m on m.id=j.id order by starts desc");
            case 7 -> query(db,"select *,case when expiry<current_date then 'Expired' when expiry<=current_date+30 then 'Expiring' else 'Valid' end status from policies order by expiry");
            case 8 -> query(db,"select * from accounts order by id");
            default -> throw new IllegalArgumentException();
        };
    }
    Map<String,List<Row>> overview(Connection db) throws SQLException {
        Map<String,List<Row>> data=new HashMap<>();
        data.put("fleet",query(db,"select status,count(*) n from "+(user.mechanic()?"workshop":"fleet")+" where status<>'Archived' group by status"));
        if(user.manager()) data.put("revenue",query(db,"select * from monthly order by month"));
        if(!user.mechanic()){
            data.put("popular",query(db,"select * from popular order by rentals desc,id limit 3"));
            data.put("due",query(db,"select * from bookings where state='Active' or status='At risk' order by ends"));
        }
        if(user.manager()||user.mechanic()) data.put("jobs",page(db,6));
        if(user.manager()) data.put("policies",page(db,7));
        return data;
    }
    static String conflict(Connection db) throws SQLException {
        var save=db.setSavepoint();
        try {
            var row=query(db,"select a.vehicle_id,a.starts,a.ends,(select id from customers where blocked_at is null and not archived limit 1) customer_id from vehicle_allocations a join vehicles v on v.id=a.vehicle_id where a.state<>'Cancelled' and v.operational='Ready' limit 1").getFirst();
            query(db,"select reserve(?,?,?,?,staff())",
                row.get("vehicle_id"),row.get("customer_id"),((LocalDateTime)row.get("starts")).atZone(ZoneId.of("Africa/Algiers")).toOffsetDateTime(),
                ((LocalDateTime)row.get("ends")).atZone(ZoneId.of("Africa/Algiers")).toOffsetDateTime());
            throw new SQLException("Unexpected overlap");
        } catch(SQLException ex){
            if(!"23P01".equals(ex.getSQLState())) throw ex;
            return ex.getSQLState();
        } finally {db.rollback(save);}
    }
}


