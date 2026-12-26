package flow;

import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.scene.canvas.*;
import javafx.geometry.*;
import javafx.scene.text.Font;
import java.util.*;
import java.time.*;
import java.time.format.*;
import java.util.function.*;
import flow.Store.Row;

class Overview extends Style {
    final Store.User user;
    final Map<String,List<Row>> data;
    final BiConsumer<Integer,String> open;
    final String[] colors={"#6b24cb","#099c49","#ed5b12","#235cd2"};
    final String[] surfaces={"#f0eafb","#e6f8ee","#fff0e7","#e7f0ff"};
    final String[] disks={"#e3d2fc","#cdf3dc","#ffdfca","#d0e4ff"};
    final String[] states={"","Available","Rented","Service","Reserved"};
    final int[] counts=new int[5];
    final String ink;
    Overview(Store.User user,Map<String,List<Row>> data,boolean fr,boolean dark,BiConsumer<Integer,String> open){
        this.user=user;
        this.data=data;
        this.fr=fr;
        this.open=open;
        ink=dark?"#f5f1ff":"#211c3d";
        for(Row r:data.get("fleet")){
            int n=(int)r.n("n");
            counts[0]+=n;
            counts[switch(r.s("status")){case "Rented"->2;case "Reserved"->4;case "Service"->3;default->1;}]+=n;
        }
    }
    HBox title(int index,String text){
        return row(11,icon(index,26,ink),label(text,"heading"));
    }
    Node badge(int index,String background,String colour,int size){
        StackPane b=new StackPane(icon(index,size-21,colour));
        b.setMinSize(size,size);
        b.setStyle("-fx-background-color:"+background+";-fx-background-radius:17;");
        return b;
    }
    HBox split(Region first,Region second,double ratio){
        HBox box=row(17,first,second);
        first.setMinWidth(0);
        second.setMinWidth(0);
        first.prefWidthProperty().bind(box.widthProperty().subtract(17).multiply(ratio));
        second.prefWidthProperty().bind(box.widthProperty().subtract(17).multiply(1-ratio));
        return box;
    }
    VBox render(){
        HBox tiles=row(15);
        String[] names={t("Total vehicles","Total véhicules"),word("Available"),word("Rented"),t("In service","En entretien")};
        for(int i=0;i<4;i++){
            int index=i;
            HBox tile=row(18,badge(new int[]{2,9,10,6}[i],disks[i],colors[i],58),
                new VBox(-5,label(""+counts[i],"big"),label(names[i],"bold")));
            tile.getStyleClass().add("tile");
            tile.setStyle("-fx-background-color:"+surfaces[i]);
            tile.setMinWidth(0);
            tile.prefWidthProperty().bind(tiles.widthProperty().subtract(45).divide(4));
            tile.setOnMouseClicked(e->open.accept(2,states[index]));
            tiles.getChildren().add(tile);
        }
        VBox left=user.manager()?revenue():tasks();
        VBox bottom=user.mechanic()?tasks():popular();
        return new VBox(14,tiles,split(left,donut(),.59),split(bottom,alerts(),.62));
    }
    String money(double value){
        return String.format(fr?Locale.FRANCE:Locale.US,"%,.0f DZD",value);
    }
    VBox revenue(){
        List<Row> months=data.get("revenue");
        double current=months.getLast().n("revenue"),prior=months.get(10).n("revenue");
        Label figure=label(money(current),"big");
        Label trend=label(prior==0?"—":String.format("%+.1f%%",100*(current/prior-1)),"pill");
        trend.setStyle("-fx-background-color:#ffffff22;-fx-text-fill:#8bfbc8");
        HBox top=row(10,icon(11,24,"white"),label(t("Monthly revenue","Revenus mensuels"),"heading"),space(),label(t("12 months","12 mois"),""));
        Canvas chart=new Canvas(500,138);
        VBox box=new VBox(2,top,figure,row(10,trend,label(t("vs. previous month","par rapport au mois précédent"),"")),chart);
        box.getStyleClass().add("revenue");
        chart.widthProperty().bind(box.widthProperty().subtract(42));
        double peak=months.stream().mapToDouble(r->r.n("revenue")).max().orElse(0);
        double step=Math.max(100000,Math.ceil(peak/500000)*100000);
        double[] ys=months.stream().mapToDouble(r->112-97*r.n("revenue")/(5*step)).toArray();
        Tooltip tooltip=new Tooltip();
        Tooltip.install(chart,tooltip);
        chart.widthProperty().addListener((o,old,v)->draw(chart,months,step,ys));
        chart.setOnMouseMoved(e->{
            int i=Math.clamp(Math.round((e.getX()-48)*11/(chart.getWidth()-72)),0,11);
            tooltip.setText(months.get(i).s("month")+"  •  "+money(months.get(i).n("revenue")));
            figure.setText(money(months.get(i).n("revenue")));
        });
        chart.setOnMouseExited(e->figure.setText(money(current)));
        chart.setOnMouseClicked(e->open.accept(4,"Monthly revenue"));
        return box;
    }
    void draw(Canvas chart,List<Row> months,double step,double[] ys){
        GraphicsContext g=chart.getGraphicsContext2D();
        double w=chart.getWidth(),dx=(w-72)/11;
        g.clearRect(0,0,w,144);
        g.setFont(Font.font("Lato",13));
        g.setStroke(Color.web("#ffffff4a"));
        g.setFill(Color.WHITE);
        for(int i=0;i<=5;i++){
            int y=112-i*19;
            g.strokeLine(48,y,w-22,y);
            g.fillText(String.format(Locale.US,"%.1fM",i*step/1e6),0,y+4);
        }
        g.beginPath();
        g.moveTo(48,112);
        for(int i=0;i<12;i++)g.lineTo(48+i*dx,ys[i]);
        g.lineTo(w-24,112);
        g.closePath();
        g.setFill(new LinearGradient(0,0,0,112,false,CycleMethod.NO_CYCLE,
            new Stop(0,Color.web("#ffffff85")),new Stop(1,Color.web("#ffffff09"))));
        g.fill();
        g.setStroke(Color.WHITE);
        g.setLineWidth(3);
        g.setFill(Color.WHITE);
        for(int i=0;i<12;i++){
            double x=48+i*dx;
            if(i>0)g.strokeLine(x-dx,ys[i-1],x,ys[i]);
            g.fillOval(x-4,ys[i]-4,8,8);
            String month=LocalDate.parse(months.get(i).s("month")).getMonth().getDisplayName(TextStyle.SHORT,fr?Locale.FRENCH:Locale.ENGLISH);
            g.fillText(month,x-13,133);
        }
        g.setLineWidth(1);
    }
    VBox donut(){
        VBox legend=new VBox(17);
        StackPane circle=new StackPane();
        Group ring=new Group();
        circle.getChildren().add(ring);
        double angle=90;
        for(int i=1;i<=(counts[4]>0?4:3);i++){
            double fraction=counts[0]==0?0:(double)counts[i]/counts[0];
            double length=fraction*360;
            String colour=new String[]{"","#75df91","#ffc4a5","#a6cdfb","#bd9bee"}[i];
            Arc arc=new Arc(0,0,79,79,angle,-length);
            arc.setFill(null);
            arc.setStroke(Color.web(colour));
            arc.setStrokeWidth(36);
            arc.setType(ArcType.OPEN);
            ring.getChildren().add(arc);
            angle-=length;
            HBox item=row(10,new Circle(8,Color.web(colour)),label(i==3?t("In service","En entretien"):word(states[i]),"bold"),space(),
                label(String.format("%d (%.1f%%)",counts[i],fraction*100),"bold"));
            int index=i;
            item.setOnMouseClicked(e->open.accept(2,states[index]));
            item.getStyleClass().add("click");
            legend.getChildren().add(item);
        }
        VBox text=new VBox(-4,label(""+counts[0],"big"),label(t("Vehicles","Véhicules"),"muted"));
        text.setAlignment(Pos.CENTER);
        circle.getChildren().add(text);
        circle.setMinSize(196,196);
        legend.setAlignment(Pos.CENTER_LEFT);
        HBox content=row(20,circle,grow(legend));
        content.setAlignment(Pos.CENTER);
        VBox.setVgrow(content,Priority.ALWAYS);
        return card(title(2,t("Fleet breakdown","Répartition de la flotte")),content);
    }
    VBox popular(){
        HBox head=title(12,t("Most rented","Les plus loués"));
        head.getChildren().addAll(space(),label(t("All time","Depuis l’ouverture"),"muted"));
        HBox list=row(12);
        for(Row item:data.get("popular")){
            Node picture=photo(item.s("photo"),245,116);
            VBox tile=new VBox(9,picture,row(6,label(item.s("model"),"bold"),space(),label((int)item.n("rentals")+" "+t("rentals","locations"),"pill")));
            tile.setMinWidth(0);
            tile.prefWidthProperty().bind(list.widthProperty().subtract(24).divide(3));
            tile.getStyleClass().add("click");
            tile.setOnMouseClicked(e->open.accept(2,item.s("plate")));
            list.getChildren().add(tile);
        }
        return card(head,list);
    }
    VBox tasks(){
        VBox box=card(title(1,t("Today’s tasks","Tâches du jour")));
        for(Row item:data.get(user.mechanic()?"jobs":"due")){
            if(!user.mechanic()&&item.s("status").equals("Active")&&!item.s("ends").startsWith(LocalDate.now().toString()))continue;
            if(item.s("state").equals("Closed")||item.s("state").equals("Cancelled"))continue;
            if(box.getChildren().size()>4)break;
            HBox line=row(12,label(item.s("model"),"bold"),label(item.s("plate"),"muted"),space(),
                label(word(item.s(user.mechanic()?"state":"status")),"pill"));
            line.setOnMouseClicked(e->open.accept(user.mechanic()?6:1,item.s("plate")));
            line.getStyleClass().add("click");
            box.getChildren().add(line);
        }
        if(box.getChildren().size()==1)box.getChildren().add(label(t("No tasks","Aucune tâche"),"muted"));
        return box;
    }
    VBox alerts(){
        VBox box=card(title(13,t("Needs attention","À surveiller")));
        if(!user.mechanic()){
            alert(box,1,"Overdue",t("Overdue rentals","Retours en retard"),t("Past the planned return","Date de retour dépassée"),"due","Overdue",1);
            if(!user.manager())alert(box,1,"At risk",t("At risk","À risque"),t("Reassign affected bookings","Réaffecter les réservations"),"due","At risk",1);
        }
        if(user.manager()||user.mechanic())
            alert(box,6,"Active",t("Maintenance","Entretien"),t("Service in progress","Interventions en cours"),"jobs","Active",2);
        if(user.manager())
            alert(box,7,"Expiring",t("Insurance expiring","Assurance à renouveler"),t("Within 30 days","Dans les 30 jours"),"policies","Expiring",3);
        if(!user.manager()&&!user.mechanic())
            alert(box,1,"Active",t("Expected returns","Retours attendus"),t("Open rentals","Locations en cours"),"due","Active",3);
        return box;
    }
    void alert(VBox box,int page,String filter,String name,String detail,String source,String status,int i){
        long count=data.get(source).stream().filter(r->r.s(source.equals("jobs")?"state":"status").equals(status)).count();
        HBox entry=row(13,badge(page,disks[i],colors[i],46),new VBox(2,label(name,"bold"),label(detail,"muted")),space(),label(""+count,"pill"),label("›","heading"));
        entry.getStyleClass().add("click");
        entry.setOnMouseClicked(e->open.accept(page,filter));
        box.getChildren().add(entry);
    }
}


