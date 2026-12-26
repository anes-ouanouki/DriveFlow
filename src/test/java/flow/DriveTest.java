package flow;

import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class DriveTest {
    @Test void localTime(){
        assertEquals("2026-02-03T14:45+01:00",Operations.time("2026-02-03 14:45").toString());
        assertThrows(java.time.format.DateTimeParseException.class,()->Operations.time("2026-02-30 10:00"));
    }
    @Test void exactMoney(){
        assertEquals("1234.50",Operations.money("1234,50").toPlainString());
        assertThrows(NumberFormatException.class,()->Operations.money("abc"));
    }
    @Test void localization(){
        Style s=new Style();
        assertEquals("Available",s.word("Available"));
        s.fr=true;
        assertEquals("Disponible",s.word("Available"));
        assertEquals("En retard",s.word("Overdue"));
    }
    @Test void reports()throws Exception{
        try(var in=Reports.class.getResourceAsStream("/queries.sql")){
            String sql=new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
            assertEquals(Reports.names(false).size(),sql.split("(?m)^-- [0-9]+\\. .*\\n").length-1);
            assertEquals(Reports.names(false).size(),Reports.names(true).size());
        }
    }
    @Test void simultaneousBooking()throws Exception{
        String secret=System.getenv("DRIVE_TEST_MANAGER");
        Assumptions.assumeTrue(secret!=null,"Requires an isolated seeded database");
        Store store=new Store("manager",secret);
        var gate=new CyclicBarrier(2);
        var when=OffsetDateTime.now().plusYears(2);
        Callable<Long> book=()->{
            try{
                return store.run(c->{
                    gate.await(8,TimeUnit.SECONDS);
                    return (Long)Store.query(c,"select reserve(?,?,?,?,?)",120L,1L,when,when.plusDays(2),store.user.id()).getFirst().get("reserve");
                });
            }catch(SQLException e){
                assertEquals("23P01",e.getSQLState());
                return 0L;
            }
        };
        try(var pool=Executors.newFixedThreadPool(2)){
            var a=pool.submit(book);
            var b=pool.submit(book);
            long one=a.get(),two=b.get();
            try{
                assertTrue((one==0)^(two==0));
            } finally {
                for(long id:new long[]{one,two})if(id!=0)store.run(c->Store.query(c,"select cancel_booking(?,true)",id));
            }
        }
    }
    public static void main(String[] args)throws Exception{
        DriveTest suite=new DriveTest();
        suite.localTime();
        suite.exactMoney();
        suite.localization();
        suite.reports();
        System.out.println("PASS 4 unit tests");
        if(System.getenv("DRIVE_TEST_MANAGER")==null)System.out.println("SKIP concurrent JDBC test");
        else {
            suite.simultaneousBooking();
            System.out.println("PASS concurrent JDBC test");
        }
    }
}
