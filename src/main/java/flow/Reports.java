package flow;

import java.util.*;
import java.sql.*;
import java.nio.charset.StandardCharsets;

class Reports {
    static List<String> names(boolean french){
        return french?List.of("Disponibilité","Modèles populaires","Revenus mensuels","Revenus par catégorie","Clients fidèles","Frais d’entretien","Retards","Impayés","Utilisation","Assurances à renouveler","Retours prévus","Réservations récentes"):
            List.of("Availability","Popular models","Monthly revenue","Category revenue","Repeat customers","Maintenance costs","Overdue rentals","Unsettled balances","Utilization","Insurance expiring","Expected returns","Recent reservations");
    }
    static List<Store.Row> availability(Connection c,java.time.LocalDate start,java.time.LocalDate end)throws SQLException{
        return Store.query(c,"select f.id,f.plate,f.model from fleet f where f.operational='Ready' and f.status not in ('Rented','Service') and not exists (select from vehicle_allocations a where a.vehicle_id=f.id and a.state<>'Cancelled' and a.starts<? and a.ends>?) order by f.id",end,start);
    }
    static List<Store.Row> run(Connection c,int index)throws Exception{
        try(var stream=Reports.class.getResourceAsStream("/queries.sql")){
            String sql=new String(stream.readAllBytes(),StandardCharsets.UTF_8);
            String[] queries=sql.split("(?m)^-- [0-9]+\\. .*\\n");
            return Store.query(c,queries[index+1].trim());
        }
    }
}

