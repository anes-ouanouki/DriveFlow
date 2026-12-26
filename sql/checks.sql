BEGIN;
SET LOCAL search_path=drive,public;
SET LOCAL TIME ZONE 'Africa/Algiers';
SET LOCAL SESSION AUTHORIZATION df_manager;
DO $$
DECLARE t timestamptz:=now(); b bigint; next_id bigint; c bigint; start_km int; amount numeric;
BEGIN
 UPDATE vehicles SET rate=5000,allowance=200,extra=20 WHERE id=100;
 b:=reserve(100,1,t,t+interval '2 days',2);
 next_id:=reserve(100,2,t+interval '2 days',t+interval '4 days',2);
 BEGIN PERFORM reserve(100,3,t,t+interval '1 hour',2); RAISE EXCEPTION 'Overlap accepted'; EXCEPTION WHEN exclusion_violation THEN NULL; END;
 BEGIN PERFORM schedule_job(100,4,t,t+interval '3 hours','Test','',0); RAISE EXCEPTION 'Service overlap'; EXCEPTION WHEN exclusion_violation THEN NULL; END;
 BEGIN PERFORM reserve(100,2,t,t+interval '1 hour',2,next_id); RAISE EXCEPTION 'Reschedule accepted'; EXCEPTION WHEN exclusion_violation THEN NULL; END;
 ASSERT (SELECT state='Booked' FROM bookings WHERE id=next_id);
 BEGIN PERFORM reserve(100,320,t,t+interval '1 hour',2); RAISE EXCEPTION 'Blacklist'; EXCEPTION WHEN raise_exception THEN IF SQLERRM<>'BLOCKED' THEN RAISE; END IF; END;
 BEGIN PERFORM pickup(b,1,2,t+interval '2 days'); RAISE EXCEPTION 'Right endpoint'; EXCEPTION WHEN raise_exception THEN IF SQLERRM<>'TIME' THEN RAISE; END IF; END;
 BEGIN PERFORM pickup(b,2,2,t); RAISE EXCEPTION 'Mismatch'; EXCEPTION WHEN raise_exception THEN IF SQLERRM<>'LICENSE' THEN RAISE; END IF; END;
 UPDATE insurance_policies SET expiry=current_date WHERE vehicle_id=100;
 BEGIN PERFORM pickup(b,1,2,t); RAISE EXCEPTION 'Expired'; EXCEPTION WHEN raise_exception THEN IF SQLERRM<>'COVER' THEN RAISE; END IF; END;
 UPDATE insurance_policies SET expiry=current_date+90 WHERE vehicle_id=100;
 UPDATE customers SET blocked_at=now(),reason='Test' WHERE id=1;
 BEGIN PERFORM pickup(b,1,2,t); RAISE EXCEPTION 'Blacklist'; EXCEPTION WHEN raise_exception THEN IF SQLERRM<>'BLOCKED' THEN RAISE; END IF; END;
 UPDATE customers SET blocked_at=NULL,reason=NULL WHERE id=1;
 UPDATE vehicles SET rate=9999 WHERE id=100;
 c:=pickup(b,1,2,t);
 SELECT km INTO start_km FROM vehicles WHERE id=100;
 BEGIN PERFORM pickup(next_id,2,2,t+interval '2 days'); RAISE EXCEPTION 'Double handover'; EXCEPTION WHEN unique_violation THEN NULL; END;
 BEGIN PERFORM finish(c,start_km-1,2,t); RAISE EXCEPTION 'Mileage'; EXCEPTION WHEN check_violation THEN NULL; END;
 BEGIN PERFORM finish(c,start_km,2,t-interval '1 second'); RAISE EXCEPTION 'Time'; EXCEPTION WHEN check_violation THEN NULL; END;
 PERFORM damage(c,2,'Scratch',500,300);
 PERFORM damage(c,2,'Mirror',800,500);
 amount:=finish(c,start_km+460,2,t+interval '49 hours');
 ASSERT amount=17000, amount::text;
 ASSERT (SELECT state='Booked' FROM bookings WHERE id=next_id);
 ASSERT (SELECT km=start_km+460 FROM vehicles WHERE id=100);
 ASSERT settle(c,'Cash')=17000;
 BEGIN PERFORM settle(c,'Cash'); RAISE EXCEPTION 'Duplicate'; EXCEPTION WHEN unique_violation THEN NULL; END;
 PERFORM cancel_booking(next_id,false);
 b:=reserve(100,1,t+interval '2 days',t+interval '3 days',2);
 c:=pickup(b,1,2,t+interval '2 days');
 ASSERT finish(c,start_km+460,2,t+interval '3 days')=9999;
 BEGIN PERFORM reserve(100,1,t,t,2); RAISE EXCEPTION 'Zero duration'; EXCEPTION WHEN raise_exception THEN IF SQLERRM<>'TIME' THEN RAISE; END IF; END;
 BEGIN PERFORM reserve(100,1,t,t-interval '1 hour',2); RAISE EXCEPTION 'Negative duration'; EXCEPTION WHEN raise_exception THEN IF SQLERRM<>'TIME' THEN RAISE; END IF; END;
 RAISE NOTICE 'PASS rental lifecycle and boundaries';
END $$;
ROLLBACK;
BEGIN;
SET LOCAL SESSION AUTHORIZATION df_mechanic;
DO $$
BEGIN
 BEGIN PERFORM FROM drive.customers; RAISE EXCEPTION 'Access'; EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 BEGIN PERFORM FROM drive.payments; RAISE EXCEPTION 'Access'; EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 ASSERT NOT EXISTS (SELECT FROM drive.assigned_jobs WHERE mechanic_id<>drive.staff());
 BEGIN PERFORM drive.service_step(1,'Closed',''); RAISE EXCEPTION 'Assignment'; EXCEPTION WHEN raise_exception THEN IF SQLERRM<>'DENIED' THEN RAISE; END IF; END;
 RAISE NOTICE 'PASS mechanic restrictions';
END $$;
ROLLBACK;
BEGIN;
SET LOCAL SESSION AUTHORIZATION df_agent;
DO $$
BEGIN
 BEGIN PERFORM FROM drive.monthly; RAISE EXCEPTION 'Access'; EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 BEGIN UPDATE drive.customers SET reason=NULL; RAISE EXCEPTION 'Access'; EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 BEGIN PERFORM FROM drive.users; RAISE EXCEPTION 'Access'; EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 RAISE NOTICE 'PASS agent restrictions';
END $$;
ROLLBACK;
