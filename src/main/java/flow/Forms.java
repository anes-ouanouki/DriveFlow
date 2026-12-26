package flow;

import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.geometry.*;
import javafx.util.StringConverter;
import java.util.*;
import java.util.function.*;
import java.time.*;
import java.time.format.*;
import flow.Store.Row;

class Forms extends Style {
    final Drive app;
    final Operations service;
    final int page;
    final List<Supplier<String>> values=new ArrayList<>();
    final GridPane fields=new GridPane();
    Map<String,List<Row>> options;
    Row record;
    Forms(Drive app){
        this.app=app;
        service=new Operations(app.db);
        page=app.page;
        fr=app.ui.fr;
        fields.setVgap(10);
        fields.setHgap(20);
    }
    String get(String key){return record==null?"":record.s(key);}
    void load(int type,Row r,Runnable done){
        record=r;
        app.run(()->service.options(type,r),data->{options=data;done.run();});
    }
    void field(String name,Control control,Supplier<String> value){
        control.setPrefWidth(330);
        fields.addRow(values.size(),label(name,"bold"),control);
        values.add(value);
    }
    void input(String name,String initial){
        TextField text=new TextField(initial);
        field(name,text,()->text.getText().strip());
    }
    void select(String name,String initial,String... choices){
        ComboBox<String> box=new ComboBox<>();
        box.getItems().addAll(choices);
        box.setConverter(new StringConverter<>(){
            public String toString(String s){return s==null?"":word(s);}
            public String fromString(String s){return s;}
        });
        box.setValue(initial.isEmpty()?choices[0]:initial);
        field(name,box,box::getValue);
    }
    void pick(String key,String name,String initial){
        ComboBox<String> box=new ComboBox<>();
        List<Row> rows=options.get(key);
        for(Row r:rows){
            String entry=r.id()+" • "+r.s("name");
            box.getItems().add(entry);
            if(initial.equals(r.s("id")))box.setValue(entry);
        }
        box.setEditable(true);
        box.setPromptText(t("Select or enter ID","Choisir ou saisir le numéro"));
        field(name,box,()->box.getEditor().getText().split(" ")[0]);
    }
    void dates(){
        LocalDateTime now=LocalDateTime.now().withSecond(0).withNano(0);
        DateTimeFormatter fmt=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        input(t("Start","Début")+" (yyyy-MM-dd HH:mm)",get("starts").isEmpty()?now.format(fmt):get("starts").replace('T',' '));
        input(t("End","Fin")+" (yyyy-MM-dd HH:mm)",get("ends").isEmpty()?now.plusDays(2).format(fmt):get("ends").replace('T',' '));
    }
    void bookingForCar(Row car){
        load(1,null,()->{
            pick("vehicle",t("Vehicle","Véhicule"),car.s("id"));
            pick("customer",t("Customer","Client"),"");
            dates();
            show(t("Reservation","Réservation"),"reserve","walk");
        });
    }
    void booking(Row r){
        load(1,r,()->{
            pick("vehicle",t("Vehicle","Véhicule"),get("vehicle_id"));
            pick("customer",t("Customer","Client"),get("customer_id"));
            dates();
            if(r!=null)fields.getChildren().get(3).setDisable(true);
            show(t("Reservation","Réservation"),"reserve",r==null?"walk":null);
        });
    }
    void show(String title,String command,String extra){
        Dialog<ButtonType> dialog=new Dialog<>();
        dialog.initOwner(app.stage);
        dialog.setTitle(title);
        var pane=dialog.getDialogPane();
        pane.getStylesheets().add(app.css());
        if(app.dark)pane.getStyleClass().add("dark");
        ButtonType save=new ButtonType(t("Save","Enregistrer"),ButtonBar.ButtonData.OK_DONE);
        ButtonType walk=new ButtonType(t("Walk-in now","Départ immédiat"),ButtonBar.ButtonData.OTHER);
        pane.getButtonTypes().addAll(save,ButtonType.CANCEL);
        if(extra!=null)pane.getButtonTypes().add(walk);
        pane.lookupButton(save).getStyleClass().add("primary");
        ScrollPane scroll=new ScrollPane(fields);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(Math.min(535,values.size()*57));
        pane.setContent(scroll);
        dialog.showAndWait().ifPresent(result->{
            if(result==save||result==walk)save(result==save?command:extra,values.stream().map(Supplier::get).toList());
        });
    }
    void save(String command,List<String> args){
        app.run(()->service.execute(command,record,args),amount->{
            app.navigate(page,app.filter);
            app.notifyUser(t("Saved","Enregistré")+(amount==null?"":" • "+amount+" DZD"));
        });
    }
    void edit(Row r){
        load(page,r,()->{
            switch(page){
                case 2->{
                    pick("model",t("Model","Modèle"),get("model_id"));
                    input(t("Plate","Immatriculation"),get("plate"));
                    input("VIN",get("vin"));
                    input(t("Year","Année"),get("year"));
                    input(t("Colour","Couleur"),get("colour"));
                    select("Transmission",get("transmission"),"Manual","Automatic");
                    select(t("Fuel","Carburant"),get("fuel"),"Petrol","Diesel","Hybrid","Electric");
                    input("km",get("km"));
                    input(t("DZD per day","DZD par jour"),get("rate"));
                    input(t("Included km/day","Km inclus par jour"),get("allowance"));
                    input(t("DZD per extra km","DZD par km supplémentaire"),get("extra"));
                    String[] file={get("photo")};
                    Button photo=button(t("Choose photo","Choisir une photo"),()->{});
                    photo.setOnAction(e->{
                        FileChooser chooser=new FileChooser();
                        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG / JPEG","*.png","*.jpg","*.jpeg"));
                        var f=chooser.showOpenDialog(app.stage);
                        if(f!=null){file[0]=f.getAbsolutePath();photo.setText(f.getName());}
                    });
                    field("Photo",photo,()->file[0]);
                    select(t("State","État"),get("operational"),"Ready","Offline","Archived");
                    show(t("Vehicle","Véhicule"),"vehicle",null);
                }
                case 3->{
                    input(t("Name","Nom"),get("name"));
                    input(t("Phone","Téléphone"),get("phone"));
                    input("Email",get("email"));
                    input(t("Birth date","Naissance")+" (yyyy-MM-dd)",get("birth"));
                    show(t("Customer","Client"),"client",null);
                }
                case 6->{
                    pick("vehicle",t("Vehicle","Véhicule"),"");
                    pick("mechanic",t("Mechanic","Mécanicien"),"");
                    dates();
                    input(t("Service","Entretien"),"");
                    input("Notes","");
                    input(t("Cost","Coût")+" DZD","0");
                    show(t("Maintenance","Entretien"),"job",null);
                }
                case 7->{
                    pick("vehicle",t("Vehicle","Véhicule"),get("vehicle_id"));
                    input(t("Provider","Assureur"),get("provider"));
                    input(t("Number","Numéro"),get("number"));
                    input(t("Issued","Émission")+" (yyyy-MM-dd)",get("issued"));
                    input(t("Expiry","Expiration")+" (yyyy-MM-dd)",get("expiry"));
                    show(t("Insurance","Assurance"),"policy",null);
                }
                case 8->{
                    input(t("Name","Nom"),get("name"));
                    input("Contact",get("contact"));
                    input(t("Username","Identifiant"),get("username"));
                    select(t("Role","Rôle"),get("role"),"agent","mechanic","manager","admin");
                    if(r!=null){
                        fields.getChildren().get(5).setDisable(true);
                        fields.getChildren().get(7).setDisable(true);
                    }
                    PasswordField pass=new PasswordField();
                    field(t("New password","Nouveau mot de passe"),pass,pass::getText);
                    show(t("Staff","Personnel"),"staff",null);
                }
            }
        });
    }
    void details(Row r){
        int type=page==5?1:page;
        load(type,r,()->{
            VBox box=new VBox(12);
            box.setPrefWidth(740);
            FlowPane actions=new FlowPane(9,9);
            box.getChildren().add(actions);
            if(type==2)box.getChildren().add(photo(get("photo"),320,130));
            FlowPane facts=new FlowPane(15,10);
            for(String key:r.keySet()){
                if(r.get(key)==null||key.equals("photo"))continue;
                facts.getChildren().add(new VBox(2,label(app.ui.caption(key),"muted"),label(app.ui.value(r,key),"bold")));
            }
            box.getChildren().add(facts);
            for(String key:List.of("license","balance","damage","history")){
                if(!options.containsKey(key)||options.get(key).isEmpty())continue;
                String title=switch(key){
                    case "license"->t("Licences","Permis");
                    case "balance"->t("Balance • DZD","Solde • DZD");
                    case "damage"->t("Damage","Dégâts");
                    default->t("History","Historique");
                };
                box.getChildren().add(label(title,"heading"));
                for(Row row:options.get(key)){
                    HBox lines=row(12);
                    for(String field:row.keySet()){
                        if(key.equals("history")&&!List.of("id","plate","customer","starts","ends","status").contains(field))continue;
                        if(key.equals("balance")&&List.of("id","reservation_id","rate","extra").contains(field))continue;
                        lines.getChildren().add(new VBox(label(app.ui.caption(field),"muted"),label(app.ui.value(row,field),"bold")));
                    }
                    box.getChildren().add(lines);
                }
            }
            if(type==1)rental(actions);
            if(type==3){
                action(actions,t("Add licence","Ajouter un permis"),()->{
                    input(t("Number","Numéro"),"");
                    input(t("Issued","Émission")+" (yyyy-MM-dd)","");
                    input(t("Expiry","Expiration")+" (yyyy-MM-dd)","");
                    show(t("Licence","Permis"),"license",null);
                });
                if(app.user.manager())action(actions,get("reason").isEmpty()?t("Blacklist","Bloquer"):t("Unblock","Débloquer"),()->{
                    if(get("reason").isEmpty()){
                        input(t("Reason","Motif"),"");
                        show(t("Blacklist","Bloquer"),"block",null);
                    }else confirm("unblock");
                });
                action(actions,get("archived").equals("true")?t("Restore","Restaurer"):t("Archive","Archiver"),()->confirm("archive"));
                action(actions,t("Delete","Supprimer"),()->confirm("deleteClient"));
            }
            if(type==2&&!app.user.mechanic())action(actions,t("Reserve","Réserver"),()->bookingForCar(r));
            if(type==2&&app.user.manager())action(actions,t("Delete","Supprimer"),()->confirm("deleteVehicle"));
            if(type==6&&List.of("Booked","Active").contains(get("state"))){
                if(get("state").equals("Booked"))action(actions,t("Start","Démarrer"),()->step("Active"));
                else action(actions,t("Complete","Terminer"),()->step("Closed"));
                action(actions,"Notes",()->step(get("state")));
                if(app.user.manager()&&get("state").equals("Booked"))action(actions,t("Cancel","Annuler"),()->step("Cancelled"));
            }
            if(type==8&&r.id()!=app.user.id())action(actions,get("enabled").equals("true")?t("Disable","Désactiver"):t("Enable","Activer"),()->confirm("toggle"));
            if(type==3||type==8||app.user.manager()&&List.of(2,7).contains(type))
                action(actions,t("Edit","Modifier"),()->edit(r));
            ScrollPane scroll=new ScrollPane(box);
            scroll.setPrefViewportHeight(Math.min(540,160+box.getChildren().size()*48));
            app.ui.dialog(app.ui.name(page)+"  #"+r.id(),scroll);
        });
    }
    void action(FlowPane box,String title,Runnable run){
        box.getChildren().add(button(title,()->{
            box.getScene().getWindow().hide();
            run.run();
        }));
    }
    void confirm(String cmd){
        Alert dialog=new Alert(Alert.AlertType.CONFIRMATION,t("Confirm this action?","Confirmer cette action ?"));
        dialog.initOwner(app.stage);
        dialog.showAndWait().filter(b->b==ButtonType.OK).ifPresent(b->save(cmd,List.of()));
    }
    void step(String state){
        values.add(()->state);
        input("Notes",get("notes"));
        show(word(state),"step",null);
    }
    void rental(FlowPane box){
        if(get("state").equals("Booked")){
            action(box,t("Reschedule","Replanifier"),()->booking(record));
            action(box,t("Cancel","Annuler"),()->confirm("cancel"));
            action(box,t("Delete","Supprimer"),()->confirm("deleteBooking"));
            action(box,t("Pickup","Départ"),()->{
                pick("license",t("Licence","Permis"),options.get("license").isEmpty()?"":options.get("license").getFirst().s("id"));
                show(t("Pickup","Départ"),"pickup",null);
            });
        }
        if(get("state").equals("Active")){
            action(box,t("Return","Retour"),()->{
                input(t("Return km","Km au retour"),get("start_km"));
                damageFields();
                show(t("Return","Retour"),"return",null);
            });
        }
        if(get("state").equals("Active")||get("status").equals("Unpaid")){
            action(box,t("Add damage","Ajouter un dégât"),()->{
                damageFields();
                show(t("Damage","Dégâts"),"damage",null);
            });
        }
        if(get("status").equals("Unpaid"))action(box,t("Settle","Encaisser"),()->{
            select(t("Method","Mode"),"","Cash","Card","Transfer");
            show(options.get("balance").getFirst().s("total")+" DZD","settle",null);
        });
    }
    void damageFields(){
        input(t("Damage description","Description des dégâts"),"");
        input(t("Repair estimate","Estimation")+" DZD","0");
        input(t("Customer charge","Montant facturé")+" DZD","0");
    }
}


