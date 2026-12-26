SET search_path=drive,public;
SET TIME ZONE 'Africa/Algiers';
-- Next 48 hours. Monthly and category totals use payment dates over 12 calendar months.
-- Utilization uses actual rental seconds / (non-archived vehicles × 30 × 86400).
-- Other totals are lifetime. Insurance includes today through day 30.
-- 1. Availability
SELECT f.id,f.plate,f.model FROM fleet f WHERE operational='Ready' AND NOT EXISTS (SELECT FROM vehicle_allocations a WHERE a.vehicle_id=f.id AND a.state<>'Cancelled' AND a.starts<now()+interval '2 days' AND a.ends>now()) AND status NOT IN ('Rented','Service') ORDER BY f.id;
-- 2. Popular models
SELECT model,count(*) rentals FROM bookings WHERE contract IS NOT NULL GROUP BY model HAVING count(*)>=2 ORDER BY rentals DESC;
-- 3. Monthly revenue
SELECT month,revenue FROM monthly ORDER BY month;
-- 4. Category revenue
SELECT f.category,sum(p.amount) collected FROM fleet f JOIN bookings b ON f.id=b.vehicle_id JOIN payments p ON p.contract_id=b.contract WHERE p.status='Success' AND p.paid>=date_trunc('month',now())-interval '11 months' GROUP BY f.category ORDER BY collected DESC;
-- 5. Repeat customers
SELECT c.id,c.name,count(*) rentals FROM customers c JOIN bookings b ON b.customer_id=c.id WHERE b.contract IS NOT NULL GROUP BY c.id HAVING count(*)>1 ORDER BY rentals DESC;
-- 6. Maintenance costs
SELECT j.model,sum(m.cost) total,round(avg(m.cost),2) average FROM maintenance m JOIN jobs j ON j.id=m.id WHERE j.completed IS NOT NULL GROUP BY j.model;
-- 7. Overdue rentals
SELECT id,model,plate,customer,ends FROM bookings WHERE status='Overdue' ORDER BY ends;
-- 8. Unsettled balances
SELECT b.id,b.customer,b.plate,t.total FROM bookings b JOIN balances t ON t.id=b.contract WHERE b.status='Unpaid' ORDER BY t.total DESC;
-- 9. Utilization
SELECT f.category,round(100*sum(greatest(0,extract(epoch FROM least(coalesce(b.returned,now()),now())-greatest(b.pickup,now()-interval '30 days'))))/(count(DISTINCT f.id)*2592000),2) percent_used FROM fleet f LEFT JOIN bookings b ON b.vehicle_id=f.id AND b.contract IS NOT NULL WHERE f.operational<>'Archived' GROUP BY f.category;
-- 10. Insurance expiring
SELECT id,plate,model,provider,expiry FROM policies WHERE expiry BETWEEN current_date AND current_date+30 ORDER BY expiry;
-- 11. Expected returns
SELECT id,model,customer,ends FROM bookings WHERE state='Active' ORDER BY ends;
-- 12. Recent reservations
SELECT id,model,customer,created,status FROM bookings ORDER BY created DESC LIMIT 30;
