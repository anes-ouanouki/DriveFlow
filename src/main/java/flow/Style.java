package flow;

import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.scene.image.*;
import javafx.geometry.*;
import java.nio.file.*;
import java.util.*;

class Style {
    boolean fr;
    String t(String en,String french){return fr?french:en;}
    static final String[] FR={"Vue d’ensemble","Réservations","Flotte","Clients","Rapports","Finances","Entretien","Assurances","Personnel"};
    static final String[] ICONS={
        "M2 11L12 2 22 11M4 9V22H9V14H15V22H20V9",
        "M4 5H20Q22 5 22 7V20Q22 22 20 22H4Q2 22 2 20V7Q2 5 4 5M7 2V8M17 2V8M2 11H22",
        "M3 10L6 4H18L21 10M3 10H21L22 12V19H2V12ZM5 19V22M19 19V22M6 14H7M17 14H18",
        "M15 21V19Q15 15 8 15T1 19V21M12 7A4 4 0 1 1 4 7A4 4 0 1 1 12 7M16 4Q22 8 16 11M18 15Q23 16 23 21",
        "M3 21V13H7V21ZM10 21V8H14V21ZM17 21V3H21V21Z",
        "M3 6L19 3V6M3 6H21V21H3ZM21 12H15V16H21",
        "M21 4L16 9 12 5 17 1Q9 0 9 9L2 17Q0 21 5 22L14 13Q24 13 21 4",
        "M12 1L22 5V11Q22 18 12 23Q2 18 2 11V5ZM8 11L11 14 16 9",
        "M12 2L15 3 16 6 20 6 22 10 20 13 22 16 19 20 16 19 14 22 10 22 8 19 5 20 2 16 4 13 2 10 4 6 8 6 9 3ZM16 12A4 4 0 1 1 8 12A4 4 0 1 1 16 12",
        "M21 12A9 9 0 1 1 3 12A9 9 0 1 1 21 12M8 12L11 15 17 9",
        "M21 8A6 6 0 1 1 9 8A6 6 0 1 1 21 8M10 12L2 20V22H6V19H9V16H12V14M16 7H17",
        "M4 6A8 3 0 1 1 20 6A8 3 0 1 1 4 6V18Q12 24 20 18V6M4 12Q12 18 20 12",
        "M2 6L6 10 12 3 18 10 22 6 19 19H5ZM5 22H19",
        "M12 2L23 21H1ZM12 9V14M12 17V18",
        "M17 10A7 7 0 1 1 3 10A7 7 0 1 1 17 10M15 15L22 22",
        "M18 18Q6 19 8 4Q-2 12 8 20Q14 24 18 18",
        "M3 4H21M3 12H21M3 20H21",
        "M10 3H3V21H10M8 12H22M17 7L22 12 17 17"
    };
    static Node icon(int index,int size,String colour){
        SVGPath path=new SVGPath();
        path.setContent(ICONS[index]);
        path.setFill(null);
        path.setStroke(Color.web(colour));
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);
        path.setStrokeWidth(2);
        Group g=new Group(path);
        g.setScaleX(size/24.0);
        g.setScaleY(size/24.0);
        StackPane box=new StackPane(g);
        box.setMinSize(size,size);
        box.setMaxSize(size,size);
        return box;
    }
    static Node logo(boolean white){
        SVGPath path=new SVGPath();
        path.setContent("M13 2H35C53 2 59 14 53 29C49 39 40 44 27 44H1L12 33H28C35 33 40 30 42 24C45 17 41 13 34 13H20L18 18H8ZM7 21H32L20 29H4Z");
        path.setFill(Color.web(white?"white":"#5631D8"));
        Group g=new Group(path);
        g.setScaleX(.72);
        g.setScaleY(.72);
        return g;
    }
    static Label label(String value,String cls){
        Label l=new Label(value);
        l.getStyleClass().add(cls);
        return l;
    }
    static Button button(String text,Runnable action){
        Button b=new Button(text);
        b.setOnAction(e->action.run());
        return b;
    }
    static HBox row(double gap,Node... nodes){
        HBox r=new HBox(gap,nodes);
        r.setAlignment(Pos.CENTER_LEFT);
        return r;
    }
    static Region space(){
        Region s=new Region();
        HBox.setHgrow(s,Priority.ALWAYS);
        return s;
    }
    static VBox card(Node... nodes){
        VBox box=new VBox(10,nodes);
        box.getStyleClass().add("card");
        return box;
    }
    static <T extends Region> T grow(T node){
        HBox.setHgrow(node,Priority.ALWAYS);
        node.setMaxWidth(Double.MAX_VALUE);
        return node;
    }
    static java.nio.file.Path photos(){return java.nio.file.Path.of(System.getProperty("user.home"),".driveflow","photos");}
    private static Image samples;
    static Node photo(String key,double w,double h){
        ImageView view=new ImageView();
        view.setFitHeight(h);
        view.setFitWidth(w);
        view.setPreserveRatio(true);
        if(key.matches("sample[123]")){
            if(samples==null) samples=new Image(Style.class.getResourceAsStream("/vehicles.png"));
            view.setImage(samples);
            int i=key.charAt(6)-'1';
            view.setViewport(new Rectangle2D(315+i*282,708,269,159));
        }else if(key.matches("[a-f0-9-]{36}")){
            view.setImage(new Image(photos().resolve(key).toUri().toString(),w,h,true,true,true));
        }
        StackPane panel=new StackPane(icon(2,45,"#9C8DCB"),view);
        if(view.getImage()!=null) panel.getChildren().removeFirst();
        panel.setPrefSize(w,h);
        panel.setMinHeight(h);
        panel.getStyleClass().add("photo");
        return panel;
    }
    String word(String en){
        if(!fr)return en;
        return switch(en){
            case "Available"->"Disponible";case "Rented"->"Loué";case "Service"->"En entretien";
            case "Booked"->"Réservé";case "Active"->"En cours";case "Closed"->"Terminé";
            case "Cancelled"->"Annulé";case "At risk"->"À risque";case "Overdue"->"En retard";
            case "Unpaid"->"Impayé";case "Archived"->"Archivé";case "Blocked"->"Bloqué";
            case "Ready"->"Prêt";case "Offline"->"Indisponible";case "Reserved"->"Réservé";
            case "Expiring"->"À renouveler";case "Expired"->"Expiré";case "Valid"->"Valide";
            case "Cash"->"Espèces";case "Card"->"Carte";case "Transfer"->"Virement";
            case "Manual"->"Manuelle";case "Automatic"->"Automatique";case "Petrol"->"Essence";
            case "Electric"->"Électrique";case "Hybrid"->"Hybride";
            case "admin"->"Administrateur";case "agent"->"Agent";case "manager"->"Gérant";case "mechanic"->"Mécanicien";
            case "Oil and filters"->"Vidange et filtres";case "true"->"Oui";case "false"->"Non";default->en;
        };
    }
}

