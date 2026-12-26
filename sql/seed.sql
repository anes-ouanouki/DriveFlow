BEGIN;
SET LOCAL search_path=drive,public;
SET LOCAL TIME ZONE 'Africa/Algiers';
CREATE TEMP TABLE anchor ON COMMIT DROP AS SELECT coalesce(nullif(current_setting('drive.reference_day',true),'')::date,current_date) AS day;
INSERT INTO brands(name) VALUES ('Hyundai'),('Renault'),('Toyota'),('Kia'),('Dacia'),('Peugeot'),('Fiat'),('Volkswagen');
INSERT INTO categories(name,description) VALUES ('SUV','Sport utility'),('Hatchback','Compact city car'),('Sedan','Four doors'),('Van','Passenger transport');
INSERT INTO models(brand_id,category_id,name) VALUES (1,1,'Tucson'),(2,2,'Clio'),(3,3,'Corolla'),(4,1,'Sportage'),(5,2,'Sandero'),(6,2,'208'),(7,3,'Tipo'),(8,4,'Caddy');
INSERT INTO employees(name,contact)
SELECT (ARRAY['Lina','Karim','Ines','Yacine','Amel','Riad'])[1+i%6]||' '||
 (ARRAY['Benali','Haddad','Mansouri','Said','Boukhalfa'])[1+i%5], 'staff'||i||'@driveflow.example'
FROM generate_series(1,20) i;
INSERT INTO users(employee_id,username,password_hash,role)
SELECT i,role||CASE WHEN i<=4 THEN '' ELSE i::text END,crypt(gen_random_uuid()::text,gen_salt('bf',10)),role
FROM generate_series(1,20) i CROSS JOIN LATERAL (SELECT (ARRAY['admin','manager','agent','mechanic'])[1+(i-1)%4] role) t;
INSERT INTO customers(name,phone,email,birth,reason,blocked_at)
SELECT (ARRAY['Nadia','Sofiane','Amine','Sara','Mehdi','Farah','Malik','Rania','Yasmine','Adel','Nassim'])[1+i%11]||' '||
 (ARRAY['Belaid','Kaci','Boudiaf','Saidi','Brahimi','Ziani','Bensaid','Hamidi','Ouali','Bensalem','Khelifi','Bouzid','Rezig'])[1+(i/11)%13],
 '0550'||lpad(i::text,6,'0'),'client'||i||'@example.org',date '1965-01-01'+(i*47%12600),
 CASE WHEN i>310 THEN 'Unresolved incident' END, CASE WHEN i>310 THEN day-2 END
FROM generate_series(1,320) i,anchor;
INSERT INTO driving_licenses(customer_id,number,issued,expiry)
SELECT id,'DZ-'||lpad(id::text,8,'0'),day-1800,day+900 FROM customers,anchor;
INSERT INTO vehicles(model_id,plate,vin,year,colour,transmission,fuel,km,rate,allowance,extra,photo)
SELECT 1+(i-1)%8, lpad(i::text,5,'0')||' 1'||(20+i%6)||' 16','DF'||lpad(i::text,15,'0'),2020+i%6,
 (ARRAY['White','Graphite','Blue','Silver'])[1+(i-1)%4],CASE WHEN i%2=0 THEN 'Manual' ELSE 'Automatic' END,
 CASE WHEN i%3=0 THEN 'Hybrid' ELSE 'Petrol' END,45000+i*105,4500+i%7*500,200,20,
 CASE WHEN i%8 IN (1,2,3) THEN 'sample'||i%8 END FROM generate_series(1,120) i;
INSERT INTO insurance_policies(vehicle_id,provider,number,issued,expiry)
SELECT id,'Atlas Assurances','ALG-'||id,day-1000,day+CASE WHEN id BETWEEN 50 AND 54 THEN id::int-44 ELSE 300 END FROM vehicles,anchor;
-- A rotating set of cars plus three high-frequency vehicles. Each slot spans two days.
INSERT INTO vehicle_allocations(vehicle_id,starts,ends,state,purpose)
SELECT CASE WHEN i%10<3 THEN 1+i%10 ELSE 4+i%117 END,
 day-(i/10)*3-3+time '09:00',day-(i/10)*3-3+2+time '09:00','Closed','Rental'
FROM generate_series(10,1209) i,anchor;
INSERT INTO vehicle_allocations(vehicle_id,starts,ends,state,purpose)
SELECT i,day-2+time '08:00',day+CASE WHEN i<=2 THEN -1 ELSE 1+i%4 END+time '18:00','Active','Rental'
FROM generate_series(1,40) i,anchor;
INSERT INTO vehicle_allocations(vehicle_id,starts,ends,state,purpose)
SELECT i,day+5+time '09:00',day+7+time '09:00',CASE WHEN i>65 THEN 'Cancelled' ELSE 'Booked' END,'Rental'
FROM generate_series(1,75) i,anchor;
INSERT INTO reservations(allocation_id,customer_id,employee_id,created,rate,allowance,extra)
SELECT a.id,1+a.id%300,3,least(a.starts,day::timestamptz)-interval '1 day',
 v.rate+greatest(0,12-(day-a.starts::date)/30)*250,v.allowance,v.extra
FROM vehicle_allocations a JOIN vehicles v ON v.id=a.vehicle_id CROSS JOIN anchor;
INSERT INTO rental_contracts(reservation_id,license_id,pickup,start_km,picked_by,returned,end_km,returned_by,state)
SELECT r.id,r.customer_id,a.starts,reading,3,CASE WHEN a.state='Closed' THEN a.ends END,
 CASE WHEN a.state='Closed' THEN reading+180 END,CASE WHEN a.state='Closed' THEN 3 END,a.state
FROM reservations r JOIN vehicle_allocations a ON a.id=r.allocation_id
JOIN vehicles v ON v.id=a.vehicle_id
CROSS JOIN LATERAL (SELECT v.km-180*count(*) AS reading FROM vehicle_allocations t
 WHERE t.vehicle_id=v.id AND t.starts>=a.starts AND t.state='Closed') q
WHERE a.state IN ('Active','Closed');
INSERT INTO damage_reports(contract_id,employee_id,recorded,description,estimate,charge)
SELECT id,3,returned,'Paint scratch',1300,800 FROM rental_contracts WHERE id%40=0 AND returned IS NOT NULL;
INSERT INTO payments(contract_id,amount,paid,method)
SELECT b.id,b.total,c.returned,'Cash' FROM balances b JOIN rental_contracts c ON c.id=b.id WHERE b.id%37<>0;
INSERT INTO vehicle_allocations(vehicle_id,starts,ends,state,purpose)
SELECT i,day-1+time '08:00',day+2+time '17:00','Active','Service' FROM generate_series(41,48) i,anchor
UNION ALL SELECT i,day-500,day-499,'Closed','Service' FROM generate_series(1,20) i,anchor
UNION ALL SELECT i,day+8,day+9,'Booked','Service' FROM generate_series(50,55) i,anchor;
INSERT INTO maintenance(allocation_id,mechanic_id,service,notes,cost,completed)
SELECT id,4+4*(id%5),'Oil and filters','Routine',3500,CASE WHEN state='Closed' THEN ends END
FROM vehicle_allocations WHERE purpose='Service';
COMMIT;
