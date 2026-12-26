package flow;

import javafx.application.*;
import javafx.animation.*;
import javafx.concurrent.Task;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.input.*;
import javafx.scene.text.Font;
import javafx.geometry.*;
import javafx.stage.*;
import javafx.util.Duration;
import java.util.*;
import java.util.function.*;
import java.util.prefs.Preferences;
import java.time.*;
import java.time.format.*;
import flow.Store.Row;

public class Drive extends Application {
    final Preferences pref=Preferences.userNodeForPackage(Drive.class);
    final UI ui=new UI();
    Stage stage;
    Store db;
    Store.User user;
    private java.nio.file.Path demoDirectory;
    boolean dark=pref.getBoolean("dark",false),wide=pref.getBoolean("wide",false);
    int page;
    String filter="";
    boolean grid=true,calendar=true;
    YearMonth month=YearMonth.now();
    final StackPane root=new StackPane();
    final BorderPane shell=new BorderPane();
    final VBox content=new VBox(12);
    final TextField search=new TextField();
    final Label toast=Style.label("","primary");
    final PauseTransition hide=new PauseTransition(Duration.seconds(4));
    int request;
    List<Row> rows=List.of();
    Map<String,List<Row>> home;
    String report="";
    final class UI extends Style {
        void signIn(){
            db=null;
            user=null;
            request++;
            TextField name=new TextField();
            PasswordField password=new PasswordField();
            name.setPromptText(t("Username","Identifiant"));
            password.setPromptText(t("Password","Mot de passe"));
            Button login=button(t("Sign in","Connexion"),()->{
                String account=name.getText().strip(),secret=password.getText();
                password.clear();
                authenticate(()->new Store(account,secret));
            });
            login.setDefaultButton(true);
            login.getStyleClass().add("primary");
            login.setMaxWidth(Double.MAX_VALUE);
            VBox panel=card(row(6,logo(false),label("DriveFlow","brand"),space(),language(),theme()),
                label(t("Staff sign in","Accès du personnel"),"heading"),name,password,login);
            if(demoDirectory!=null){
                HBox roles=row(6);
                for(String role:List.of("manager","agent","mechanic","admin"))
                    roles.getChildren().add(button(word(role),()->demoLogin(role)));
                panel.getChildren().addAll(label(t("Demo accounts","Comptes de démonstration"),"muted"),roles);
                panel.setMaxWidth(550);
            }
            panel.setMaxSize(demoDirectory==null?440:550,Region.USE_PREF_SIZE);
            panel.setSpacing(20);
            panel.setPadding(new Insets(32));
            root.getChildren().setAll(panel,toast);
        }
        Button language(){
            return button(t("EN","FR"),()->{
                fr=!fr;
                pref.putBoolean("fr",fr);
                refresh();
            });
        }
        Button theme(){
            Button b=button("",()->{
                dark=!dark;
                pref.putBoolean("dark",dark);
                refresh();
            });
            b.setGraphic(icon(15,20,ink()));
            b.setAccessibleText(t("Theme","Thème"));
            return b;
        }
        String ink(){return dark?"#f5f1ff":"#211c3d";}
        void refresh(){
            root.getStyleClass().remove("dark");
            if(dark)root.getStyleClass().add("dark");
            if(user==null)signIn();
            else build();
        }
        Button nav(int i,String name,Runnable action){
            Button b=button(wide?name:"",action);
            b.setGraphic(icon(i,23,"white"));
            b.setMaxWidth(Double.MAX_VALUE);
            b.setAlignment(wide?Pos.CENTER_LEFT:Pos.CENTER);
            b.setTooltip(new Tooltip(name));
            b.setAccessibleText(name);
            return b;
        }
        String name(int i){return fr?FR[i]:Store.PAGES[i];}
        void build(){
            VBox side=new VBox(9);
            side.setPrefWidth(wide?214:72);
            side.setAlignment(Pos.TOP_CENTER);
            side.getStyleClass().add("sidebar");
            HBox brand=row(4,logo(true));
            brand.setAlignment(Pos.CENTER);
            if(wide)brand.getChildren().add(label("DriveFlow","brand"));
            side.getChildren().addAll(brand,nav(16,t("Menu","Menu"),()->{
                wide=!wide;
                pref.putBoolean("wide",wide);
                build();
            }));
            for(int i=0;i<9;i++){
                if(!allowed(i))continue;
                int index=i;
                Button b=nav(i,name(i),()->navigate(index,""));
                if(page==i)b.getStyleClass().add("active");
                side.getChildren().add(b);
            }
            Region gap=new Region();
            VBox.setVgrow(gap,Priority.ALWAYS);
            side.getChildren().addAll(gap,nav(17,t("Sign out","Déconnexion"),this::signIn));
            shell.setLeft(side);
            shell.setPadding(new Insets(13,18,14,13));
            BorderPane.setMargin(side,new Insets(0,22,0,0));
            search.setPromptText(t("Search vehicles, reservations or customers…","Véhicules, réservations ou clients…")+"   Ctrl + K");
            search.setOnAction(e->global());
            HBox bar=row(12,logo(false),label("DriveFlow","brand"),icon(14,20,ink()),grow(search),
                icon(1,20,ink()),label(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy",fr?Locale.FRENCH:Locale.ENGLISH)),"bold"),
                language(),theme());
            if(!user.mechanic()){
                Button add=button("＋ "+t("New reservation","Réserver"),()->new Forms(Drive.this).booking(null));
                add.getStyleClass().add("primary");
                bar.getChildren().add(add);
            }
            shell.setTop(new BorderPane());
            ScrollPane scroll=new ScrollPane(content);
            scroll.setFitToWidth(true);
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            content.setPadding(new Insets(8,6,10,2));
            VBox body=new VBox(4,bar,scroll);
            VBox.setVgrow(scroll,Priority.ALWAYS);
            shell.setCenter(body);
            root.getChildren().setAll(shell,toast);
            render();
        }
        boolean allowed(int i){
            if(i==0||i==2)return true;
            if(user.mechanic())return i==6;
            if(i==8)return user.role().equals("admin");
            return user.manager()||i==1||i==3;
        }
        void render(){
            HBox title=row(12,label(name(page),"title"),space(),label(user.name()+"   •   "+word(user.role()),"muted"));
            content.getChildren().setAll(title);
            if(page==0){
                if(home!=null)content.getChildren().add(new Overview(user,home,fr,dark,Drive.this::navigate).render());
                return;
            }
            if(page==4)reportBar();
            else controls();
            display();
        }
        void controls(){
            TextField term=new TextField(filter);
            term.setPromptText(t("Filter…","Filtrer…"));
            HBox bar=row(9,term);
            if(page==1||page==2){
                boolean mode=page==1?calendar:grid;
                bar.getChildren().add(button(mode?t("Table","Tableau"):page==1?t("Calendar","Calendrier"):t("Grid","Grille"),()->{
                    if(page==1){calendar=!calendar;if(calendar)filter="";}
                    else grid=!grid;
                    render();
                }));
            }
            if(page==1){
                for(String status:List.of("Booked","Active","Overdue","At risk","Unpaid"))
                    bar.getChildren().add(button(word(status),()->{calendar=false;filter=status;render();}));
            }
            bar.getChildren().add(space());
            if(page==3||page==8||user.manager()&&List.of(2,6,7).contains(page)){
                Button create=button("＋ "+t("Add","Ajouter"),()->new Forms(Drive.this).edit(null));
                create.getStyleClass().add("primary");
                bar.getChildren().add(create);
            }
            content.getChildren().add(bar);
            term.textProperty().addListener((o,a,b)->{
                filter=b;
                display();
            });
        }
        void display(){
            if(content.getChildren().size()>2)content.getChildren().remove(2,content.getChildren().size());
            String needle=filter.toLowerCase(Locale.ROOT).strip();
            List<Row> selected=rows.stream().filter(r->needle.isEmpty()||matches(r,needle)).toList();
            if(page==1&&calendar)content.getChildren().add(calendar(selected));
            else if(selected.isEmpty())content.getChildren().add(label(t("No records","Aucun résultat"),"muted"));
            else if(page==2&&grid)content.getChildren().add(grid(selected));
            else content.getChildren().add(table(selected));
        }
        boolean matches(Row r,String needle){
            if(List.of("available","rented","service","overdue","at risk","unpaid","expiring","active","booked").contains(needle))
                return r.s("status").equalsIgnoreCase(needle)||r.s("state").equalsIgnoreCase(needle);
            return r.values().stream().anyMatch(v->
                Objects.toString(v,"").toLowerCase(Locale.ROOT).contains(needle)||word(Objects.toString(v,"")).toLowerCase(Locale.ROOT).contains(needle));
        }
        Node grid(List<Row> results){
            FlowPane cards=new FlowPane(15,15);
            for(Row r:results){
                VBox tile=card(photo(r.s("photo"),222,108),label(r.s("model"),"heading"),
                    row(8,label(r.s("plate"),"muted"),space(),label(word(r.s("status")),"pill")),
                    label(r.s("km")+" km   "+(user.mechanic()?"":r.s("rate")+" DZD"),"bold"));
                tile.setPrefWidth(270);
                tile.getStyleClass().add("click");
                tile.setOnMouseClicked(e->detail(r));
                cards.getChildren().add(tile);
            }
            return cards;
        }
        Node calendar(List<Row> results){
            GridPane grid=new GridPane();
            grid.setHgap(6);
            grid.setVgap(6);
            for(int i=0;i<7;i++){
                ColumnConstraints col=new ColumnConstraints();
                col.setPercentWidth(100.0/7);
                grid.getColumnConstraints().add(col);
                grid.add(label(DayOfWeek.of(i+1).getDisplayName(TextStyle.SHORT,fr?Locale.FRENCH:Locale.ENGLISH),"muted"),i,0);
            }
            int offset=month.atDay(1).getDayOfWeek().getValue()-1;
            for(int i=1;i<=month.lengthOfMonth();i++){
                LocalDate day=month.atDay(i);
                VBox cell=new VBox(4,label(""+i,"bold"));
                cell.getStyleClass().add("photo");
                cell.setPadding(new Insets(8));
                cell.setMinHeight(86);
                List<Row> bookings=results.stream().filter(r->!r.s("state").equals("Cancelled")&&
                    ((LocalDateTime)r.get("starts")).isBefore(day.plusDays(1).atStartOfDay())&&
                    ((LocalDateTime)r.get("ends")).isAfter(day.atStartOfDay())).toList();
                for(Row r:bookings.stream().limit(2).toList()){
                    Button b=button(r.s("plate"),()->detail(r));
                    b.getStyleClass().add("primary");
                    b.setMaxWidth(Double.MAX_VALUE);
                    b.setStyle("-fx-font-size:12px;-fx-padding:4");
                    cell.getChildren().add(b);
                }
                if(bookings.size()>2)cell.getChildren().add(button("+"+(bookings.size()-2),()->dialog(day.toString(),table(bookings))));
                grid.add(cell,(offset+i-1)%7,1+(offset+i-1)/7);
            }
            return card(row(10,button("‹",()->{month=month.minusMonths(1);display();}),
                label(month.format(DateTimeFormatter.ofPattern("MMMM yyyy",fr?Locale.FRENCH:Locale.ENGLISH)),"heading"),
                button("›",()->{month=month.plusMonths(1);display();}),
                button(t("Today","Aujourd’hui"),()->{month=YearMonth.now();display();})),grid);
        }
        String caption(String key){
            if(!fr)return key.replace('_',' ');
            return switch(key){
                case "name"->"Nom";case "customer"->"Client";case "model"->"Modèle";case "plate"->"Immatriculation";
                case "starts"->"Début";case "ends"->"Fin";case "status","state"->"État";case "rate"->"Tarif";
                case "id"->"N°";case "customer_id"->"Client n°";case "vehicle_id"->"Véhicule n°";case "contract"->"Contrat";case "replaces"->"Remplace";case "blocked_at"->"Bloqué le";case "reason"->"Motif";case "archived"->"Archivé";case "operational"->"État technique";case "colour"->"Couleur";case "fuel"->"Carburant";case "extra"->"DZD/km";case "model_id"->"Modèle n°";case "mechanic_id"->"Mécanicien n°";case "phone"->"Téléphone";case "birth"->"Naissance";case "expiry"->"Expiration";
                case "service"->"Entretien";case "mechanic"->"Mécanicien";case "provider"->"Assureur";
                case "paid"->"Payé";case "method"->"Mode";case "role"->"Rôle";case "enabled"->"Actif";
                case "username"->"Identifiant";case "category"->"Catégorie";case "rentals"->"Locations";
                case "month"->"Mois";case "revenue"->"Revenus";case "collected"->"Encaissements";
                case "average"->"Moyenne";case "percent_used"->"Utilisation %";case "created"->"Création";
                case "number"->"Numéro";case "issued"->"Émission";case "cost"->"Coût";case "notes"->"Notes";
                case "description"->"Description";case "charge"->"Facturé";case "estimate"->"Estimation";
                case "days"->"Jours";case "late"->"Retard";case "penalty"->"Pénalité";case "mileage"->"Kilométrage";
                case "damage"->"Dégâts";case "excess"->"Excédent";case "allowance"->"Km inclus";
                case "pickup"->"Départ";case "returned"->"Retour";case "start_km"->"Km départ";case "end_km"->"Km retour";
                default->key.replace('_',' ');
            };
        }
        String value(Row r,String key){
            Object x=r.get(key);
            if(x instanceof LocalDateTime time)return time.format(DateTimeFormatter.ofPattern("dd/MM/yy HH:mm"));
            return word(r.s(key));
        }
        TableView<Row> table(List<Row> results){
            TableView<Row> table=new TableView<>();
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            table.setPrefHeight(510);
            if(results.isEmpty())return table;
            String columns=switch(page){
                case 1->"id model plate customer starts ends status";
                case 2->"id model plate km year rate status";
                case 3->"id name phone email birth status";
                case 5->"id model customer total status method paid";
                case 6->"id model plate mechanic service starts ends state";
                case 7->"id model plate provider number expiry status";
                case 8->"id name contact username role enabled";
                default->String.join(" ",results.getFirst().keySet());
            };
            for(String key:columns.split(" ")){
                if(!results.getFirst().containsKey(key))continue;
                TableColumn<Row,String> col=new TableColumn<>(caption(key));
                col.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(value(c.getValue(),key)));
                col.setMinWidth(key.equals("id")?52:91);
                if(key.equals("id"))col.setMaxWidth(76);
                table.getColumns().add(col);
            }
            table.getItems().setAll(results);
            if(page!=4){
                table.setOnMouseClicked(e->{if(e.getClickCount()==2&&table.getSelectionModel().getSelectedItem()!=null)detail(table.getSelectionModel().getSelectedItem());});
                table.setOnKeyPressed(e->{if(e.getCode()==KeyCode.ENTER&&table.getSelectionModel().getSelectedItem()!=null)detail(table.getSelectionModel().getSelectedItem());});
            }
            return table;
        }
        void detail(Row row){new Forms(Drive.this).details(row);}
        void dialog(String title,Node node){
            Dialog<Void> d=new Dialog<>();
            d.initOwner(stage);
            d.setTitle(title);
            d.getDialogPane().getStylesheets().add(css());
            if(dark)d.getDialogPane().getStyleClass().add("dark");
            d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            d.getDialogPane().setContent(node);
            d.show();
        }
        void reportBar(){
            ComboBox<String> choice=new ComboBox<>();
            choice.getItems().addAll(Reports.names(fr));
            choice.getSelectionModel().select(Math.max(0,Reports.names(false).indexOf(report)));
            DatePicker from=new DatePicker(LocalDate.now());
            DatePicker until=new DatePicker(LocalDate.now().plusDays(2));
            Button run=button(t("Run query","Exécuter"),()->{
                int index=choice.getSelectionModel().getSelectedIndex();
                report=Reports.names(false).get(index);
                var start=from.getValue();
                var end=until.getValue();
                if(index==0&&(start==null||end==null||!end.isAfter(start))){
                    notifyUser(t("End must be after start","La fin doit suivre le début"));
                    return;
                }
                Drive.this.run(()->db.run(c->index==0?Reports.availability(c,start,end):Reports.run(c,index)),data->{rows=data;display();});
            });
            Button demo=button(t("Test overlap","Tester le conflit"),()->Drive.this.run(()->db.run(Store::conflict),
                code->notifyUser(t("Overlap rejected. Changes rolled back.","Conflit refusé. Modifications annulées.")+" "+code)));
            HBox dates=row(8,label(t("From","Du"),"muted"),from,label(t("Until","Au"),"muted"),until);
            dates.setVisible(choice.getSelectionModel().getSelectedIndex()==0);
            choice.setOnAction(e->dates.setVisible(choice.getSelectionModel().getSelectedIndex()==0));
            content.getChildren().add(row(10,choice,dates,space(),run,demo));
        }
        void global(){
            String term=search.getText().strip();
            if(term.isEmpty())return;
            run(()->db.run(c->{
                Map<Integer,List<Row>> result=new LinkedHashMap<>();
                for(int i:new int[]{2,1,3,6,7,8}) if(allowed(i)){
                    var matches=db.page(c,i).stream().filter(r->r.values().stream().anyMatch(v->Objects.toString(v,"").toLowerCase().contains(term.toLowerCase()))).limit(8).toList();
                    if(!matches.isEmpty())result.put(i,matches);
                }
                return result;
            }),matches->{
                VBox list=new VBox(9);
                matches.forEach((index,items)->{
                    list.getChildren().add(label(name(index),"heading"));
                    for(Row r:items)list.getChildren().add(button("#"+r.id()+"   "+r.s("name")+" "+r.s("model")+" "+r.s("plate")+" "+r.s("customer"),()->{
                        list.getScene().getWindow().hide();
                        navigate(index,term);
                    }));
                });
                if(matches.isEmpty())list.getChildren().add(label(t("No results","Aucun résultat"),"muted"));
                ScrollPane sc=new ScrollPane(list);
                sc.setPrefViewportHeight(420);
                dialog(t("Search results","Résultats"),sc);
            });
        }
    }
    String css(){return getClass().getResource("/drive.css").toExternalForm();}
    private void authenticate(java.util.concurrent.Callable<Store> login){
        run(login,store->{
            db=store;
            user=store.user;
            navigate(0,"");
        });
    }
    private void demoLogin(String role){
        authenticate(()->new Store(role,java.nio.file.Files.readString(demoDirectory.resolve(role)).strip()));
    }
    public void start(Stage window){
        stage=window;
        if(getParameters().getNamed().containsKey("demo"))
            demoDirectory=java.nio.file.Path.of(getParameters().getNamed().get("demo"));
        for(String face:List.of("Regular","Bold","Black"))Font.loadFont(getClass().getResourceAsStream("/Lato-"+face+".ttf"),15);
        ui.fr=pref.getBoolean("fr",false);
        Scene scene=new Scene(root,1366,768);
        scene.getStylesheets().add(css());
        toast.setPadding(new Insets(14));
        StackPane.setAlignment(toast,Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast,new Insets(22));
        toast.setVisible(false);
        hide.setOnFinished(e->toast.setVisible(false));
        ui.refresh();
        scene.setOnKeyPressed(e->{
            if(user==null||!e.isControlDown())return;
            if(e.getCode()==KeyCode.K)search.requestFocus();
            if(e.getCode()==KeyCode.N&&!user.mechanic())new Forms(this).booking(null);
            if(e.getCode()==KeyCode.R)navigate(page,filter);
        });
        stage.setTitle("DriveFlow • Algiers");
        stage.setMinWidth(1120);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();
        if(demoDirectory!=null)demoLogin("manager");
    }
    void navigate(int target,String term){
        page=target;
        filter=term;
        if(page==1&&!term.isEmpty())calendar=false;
        home=null;
        rows=List.of();
        ui.build();
        if(page==0)run(()->db.run(db::overview),data->{home=data;ui.render();});
        else if(page==4){
            report=term;
            filter="";
            ui.render();
            if(!term.isEmpty())run(()->db.run(c->Reports.run(c,Reports.names(false).indexOf(term))),data->{rows=data;ui.display();});
        }else run(()->db.run(c->db.page(c,target)),data->{rows=data;ui.render();});
    }
    void notifyUser(String message){
        toast.setText(message);
        toast.setVisible(true);
        hide.playFromStart();
    }
    <T> void run(java.util.concurrent.Callable<T> job,Consumer<T> done){
        int ticket=++request;
        Task<T> task=new Task<>(){protected T call()throws Exception{return job.call();}};
        PauseTransition delay=new PauseTransition(Duration.millis(240));
        delay.setOnFinished(e->{
            if(ticket!=request)return;
            if(user==null)notifyUser(ui.t("Connecting…","Connexion…"));
            else{
                VBox skeleton=new VBox(16);
                for(int i=0;i<4;i++){
                    Region stripe=new Region();
                    stripe.setPrefHeight(78);
                    stripe.getStyleClass().add("skeleton");
                    skeleton.getChildren().add(stripe);
                }
                content.getChildren().setAll(skeleton);
            }
        });
        task.setOnSucceeded(e->{
            delay.stop();
            if(ticket!=request)return;
            if(user!=null&&content.getChildren().size()==1)ui.render();
            done.accept(task.getValue());
            FadeTransition fade=new FadeTransition(Duration.millis(140),content);
            fade.setFromValue(.75);
            fade.setToValue(1);
            fade.play();
        });
        task.setOnFailed(e->{
            delay.stop();
            if(ticket!=request)return;
            if(user!=null){
                ui.render();
                content.getChildren().add(Style.button(ui.t("Retry","Réessayer"),()->navigate(page,filter)));
            }
            notifyUser(error(task.getException()));
        });
        delay.play();
        Thread.ofVirtual().start(task);
    }
    String error(Throwable ex){
        String text=Objects.toString(ex.getMessage(),"");
        String state=ex instanceof java.sql.SQLException sql?Objects.toString(sql.getSQLState(),""):"";
        if(text.contains("BLOCKED"))return ui.t("Blocked or archived customer","Client bloqué ou archivé");
        if(text.contains("COVER"))return ui.t("Insurance must cover the return date","Assurance requise jusqu’au retour");
        if(text.contains("LICENSE"))return ui.t("Check the licence and its validity","Vérifiez le permis et sa validité");
        if(text.contains("TIME"))return ui.t("Pickup must fall inside the booking","Départ hors de la réservation");
        if(text.contains("MILEAGE"))return ui.t("Mileage cannot decrease","Le kilométrage ne peut pas diminuer");
        if(text.contains("PAID"))return ui.t("Already paid","Déjà payé");
        return switch(state){
            case "23P01"->ui.t("Vehicle already booked for this period","Véhicule déjà réservé sur cette période");
            case "23505"->ui.t("Duplicate record or vehicle already in use","Doublon ou véhicule déjà utilisé");
            case "23503"->ui.t("Referenced record. Archive it instead.","Enregistrement référencé. Archivez-le.");
            case "42501"->ui.t("Access denied","Accès refusé");
            case "28000","28P01"->ui.t("Check login and password","Vérifiez vos identifiants");
            case "08001","08006"->ui.t("Database unavailable. Retry.","Base indisponible. Réessayez.");
            default->ui.t("Check values, dates and record status","Vérifiez les valeurs, dates et l’état");
        };
    }
}




