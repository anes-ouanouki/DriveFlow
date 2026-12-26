package flow;

import java.sql.*;
import java.util.*;
import java.nio.file.*;
import java.time.*;
import java.math.BigDecimal;
import flow.Store.Row;
import static flow.Store.query;

class Operations {
    final Store db;
    Operations(Store db){this.db=db;}
    Map<String,List<Row>> options(int page,Row record)throws Exception{
        return db.run(c->{
            Map<String,List<Row>> data=new HashMap<>();
            if(!db.user.mechanic()&&(page==1||page==6||page==7))
                data.put("vehicle",query(c,"select id,model||' • '||plate name from fleet where operational<>'Archived' order by plate"));
            if(page==1)data.put("customer",query(c,"select id,name||' • '||phone name from customers where blocked_at is null and not archived order by name"));
            if(page==2&&!db.user.mechanic())data.put("model",query(c,"select m.id,b.name||' '||m.name name from models m join brands b on b.id=m.brand_id order by name"));
            if(page==6&&!db.user.mechanic())data.put("mechanic",query(c,"select * from technicians"));
            if(record!=null&&(page==1||page==3)){
                Object client=page==1?record.get("customer_id"):record.id();
                data.put("license",query(c,"select id,number name,issued,expiry from driving_licenses where customer_id=?",client));
            }
            if(record!=null&&page==1&&record.get("contract")!=null){
                data.put("balance",query(c,"select * from balances where id=?",record.get("contract")));
                data.put("damage",query(c,"select description,estimate,charge from damage_reports where contract_id=?",record.get("contract")));
            }
            if(record!=null&&(page==2&&!db.user.mechanic()||page==3)){
                data.put("history",query(c,page==2?"select * from bookings where vehicle_id=? order by starts desc":"select * from bookings where customer_id=? order by starts desc",record.id()));
            }
            return data;
        });
    }
    static OffsetDateTime time(String value){
        return LocalDateTime.parse(value.strip().replace(' ','T')).atZone(ZoneId.of("Africa/Algiers")).toOffsetDateTime();
    }
    static long number(String value){return Long.parseLong(value);}
    static BigDecimal money(String value){return new BigDecimal(value.replace(',','.'));}
    static String savePhoto(String file)throws Exception{
        Path path=Path.of(file);
        if(Files.size(path)>15000000||javax.imageio.ImageIO.read(path.toFile())==null)throw new IllegalArgumentException();
        String id=UUID.randomUUID().toString();
        Files.createDirectories(Style.photos());
        Files.copy(path,Style.photos().resolve(id));
        return id;
    }
    Object execute(String command,Row record,List<String> v)throws Exception{
        long id=record==null?0:record.id(),actor=db.user.id();
        Object contract=record==null?null:record.get("contract");
        return db.run(c->{
            switch(command){
                case "reserve"->query(c,"select reserve(?,?,?,?,?,?)",number(v.get(0)),number(v.get(1)),time(v.get(2)),time(v.get(3)),actor,id==0?null:id);
                case "walk"->query(c,"select reserve(?,?,clock_timestamp(),?,?,null)",number(v.get(0)),number(v.get(1)),time(v.get(3)),actor);
                case "cancel","deleteBooking"->query(c,"select cancel_booking(?,?)",id,command.equals("deleteBooking"));
                case "pickup"->query(c,"select pickup(?,?,?)",id,number(v.getFirst()),actor);
                case "return"->{
                    if(!v.get(1).isBlank())query(c,"select damage(?,?,?,?,?)",contract,actor,v.get(1),money(v.get(2)),money(v.get(3)));
                    return query(c,"select finish(?,?,?)",contract,Integer.valueOf(v.getFirst()),actor).getFirst().get("finish");
                }
                case "damage"->query(c,"select damage(?,?,?,?,?)",contract,actor,v.get(0),money(v.get(1)),money(v.get(2)));
                case "settle"->query(c,"select settle(?,?)",contract,v.getFirst());
                case "client"->{
                    Object[] fields={v.get(0),v.get(1),v.get(2),java.sql.Date.valueOf(v.get(3))};
                    if(id==0)query(c,"insert into customers(name,phone,email,birth) values(?,?,?,?)",fields);
                    else query(c,"update customers set name=?,phone=?,email=?,birth=? where id=?",fields[0],fields[1],fields[2],fields[3],id);
                }
                case "block"->query(c,"update customers set reason=?,blocked_at=now() where id=?",v.getFirst(),id);
                case "unblock"->query(c,"update customers set reason=null,blocked_at=null where id=?",id);
                case "archive"->query(c,"update customers set archived=not archived where id=?",id);
                case "deleteClient"->query(c,"delete from customers where id=?",id);
                case "license"->query(c,"insert into driving_licenses(customer_id,number,issued,expiry) values(?,?,?,?)",id,v.get(0),java.sql.Date.valueOf(v.get(1)),java.sql.Date.valueOf(v.get(2)));
                case "vehicle"->{
                    String photo=v.get(11);
                    if(!photo.isEmpty()&&!photo.matches("sample[123]|[a-f0-9-]{36}"))photo=savePhoto(photo);
                    Object[] fields={number(v.get(0)),v.get(1),v.get(2),Integer.valueOf(v.get(3)),v.get(4),v.get(5),v.get(6),Integer.valueOf(v.get(7)),money(v.get(8)),Integer.valueOf(v.get(9)),money(v.get(10)),photo,v.get(12)};
                    if(id==0)query(c,"insert into vehicles(model_id,plate,vin,year,colour,transmission,fuel,km,rate,allowance,extra,photo,operational) values(?,?,?,?,?,?,?,?,?,?,?,?,?)",fields);
                    else{
                        Object[] args=Arrays.copyOf(fields,14);
                        args[13]=id;
                        query(c,"update vehicles set model_id=?,plate=?,vin=?,year=?,colour=?,transmission=?,fuel=?,km=?,rate=?,allowance=?,extra=?,photo=?,operational=? where id=?",args);
                    }
                }
                case "deleteVehicle"->query(c,"delete from vehicles where id=?",id);
                case "policy"->{
                    var start=java.sql.Date.valueOf(v.get(3));
                    var end=java.sql.Date.valueOf(v.get(4));
                    if(id==0)query(c,"insert into insurance_policies(vehicle_id,provider,number,issued,expiry) values(?,?,?,?,?)",number(v.get(0)),v.get(1),v.get(2),start,end);
                    else query(c,"update insurance_policies set vehicle_id=?,provider=?,number=?,issued=?,expiry=? where id=?",number(v.get(0)),v.get(1),v.get(2),start,end,id);
                }
                case "job"->query(c,"select schedule_job(?,?,?,?,?,?,?)",number(v.get(0)),number(v.get(1)),time(v.get(2)),time(v.get(3)),v.get(4),v.get(5),money(v.get(6)));
                case "step"->query(c,"select service_step(?,?,?)",id,v.get(0),v.get(1));
                case "staff"->{
                    if(id==0){
                        if(v.get(4).isBlank())throw new IllegalArgumentException();
                        long emp=query(c,"insert into employees(name,contact) values(?,?) returning id",v.get(0),v.get(1)).getFirst().id();
                        query(c,"insert into users(employee_id,username,role,password_hash) values(?,?,?,public.crypt(gen_random_uuid()::text,public.gen_salt('bf',10)))",emp,v.get(2),v.get(3));
                    }else query(c,"update employees set name=?,contact=? where id=?",v.get(0),v.get(1),id);
                    if(!v.get(4).isBlank())query(c,"select provision(?,?)",v.get(2),v.get(4));
                }
                case "toggle"->query(c,"select toggle_user(?,?)",record.s("username"),!Boolean.TRUE.equals(record.get("enabled")));
                default->throw new IllegalArgumentException();
            }
            return null;
        });
    }
}


