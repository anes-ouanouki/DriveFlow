BEGIN;
SET LOCAL search_path=drive,pg_catalog;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
REVOKE ALL ON SCHEMA drive FROM PUBLIC;
REVOKE ALL ON ALL FUNCTIONS IN SCHEMA drive FROM PUBLIC;
CREATE ROLE df_role_admin NOLOGIN;
CREATE ROLE df_role_manager NOLOGIN;
CREATE ROLE df_role_agent NOLOGIN;
CREATE ROLE df_role_mechanic NOLOGIN;
CREATE ROLE df_provision NOLOGIN CREATEROLE;
GRANT df_role_admin,df_role_manager,df_role_agent,df_role_mechanic TO df_provision WITH ADMIN OPTION;
GRANT USAGE ON SCHEMA drive TO df_provision,df_role_admin,df_role_manager,df_role_agent,df_role_mechanic;
GRANT SELECT,UPDATE ON users TO df_provision;
GRANT SELECT ON employees TO df_provision;
GRANT EXECUTE ON FUNCTION staff() TO df_provision;
GRANT EXECUTE ON FUNCTION require_staff() TO df_role_admin,df_role_manager,df_role_agent,df_role_mechanic;
GRANT EXECUTE ON FUNCTION staff(),login(text) TO df_role_admin,df_role_manager,df_role_agent,df_role_mechanic;
GRANT SELECT ON jobs TO df_role_admin,df_role_manager;
CREATE VIEW assigned_jobs AS SELECT * FROM jobs WHERE mechanic_id=staff();
GRANT SELECT ON assigned_jobs TO df_role_mechanic;
CREATE VIEW workshop AS SELECT id,model,plate,km,year,colour,transmission,fuel,operational,status,photo FROM fleet;
GRANT SELECT ON workshop TO df_role_mechanic;
GRANT SELECT ON fleet,models,brands,categories,bookings,customers,driving_licenses,balances,damage_reports,popular TO df_role_admin,df_role_manager,df_role_agent;
GRANT SELECT ON payments,policies TO df_role_admin,df_role_manager;
GRANT SELECT ON monthly,maintenance,vehicle_allocations,rental_contracts,reservations,insurance_policies,vehicles TO df_role_admin,df_role_manager;
GRANT SELECT,INSERT,UPDATE,DELETE ON vehicles,insurance_policies TO df_role_admin,df_role_manager;
GRANT INSERT,UPDATE,DELETE ON customers,driving_licenses TO df_role_admin,df_role_manager,df_role_agent;
REVOKE UPDATE ON customers FROM df_role_agent;
GRANT UPDATE(name,phone,email,birth,archived) ON customers TO df_role_agent;
REVOKE INSERT ON customers FROM df_role_agent;
GRANT INSERT(name,phone,email,birth) ON customers TO df_role_agent;
GRANT SELECT,INSERT,UPDATE ON employees TO df_role_admin;
GRANT SELECT(id,employee_id,username,role,enabled),INSERT(employee_id,username,role,password_hash),UPDATE(enabled) ON users TO df_role_admin;
CREATE VIEW technicians AS SELECT e.id,e.name FROM employees e JOIN users u ON u.employee_id=e.id
 WHERE e.active AND u.enabled AND u.role='mechanic';
GRANT SELECT ON technicians TO df_role_admin,df_role_manager;
CREATE VIEW accounts AS SELECT e.id,e.name,e.contact,e.active,u.username,u.role,u.enabled FROM employees e JOIN users u ON u.employee_id=e.id;
GRANT SELECT ON accounts TO df_role_admin;

-- Definer rights cover only the transaction APIs. Keep the search path fixed.
DO $$
DECLARE entry regprocedure; groups text;
BEGIN
 FOR entry IN SELECT oid::regprocedure FROM pg_proc WHERE pronamespace='drive'::regnamespace
 AND proname IN ('reserve','cancel_booking','pickup','finish','damage','settle','schedule_job','service_step','subtype')
 LOOP
 EXECUTE format('ALTER FUNCTION %s SECURITY DEFINER SET search_path=drive,pg_catalog SET timezone=''Africa/Algiers''',entry);
 IF entry::text LIKE 'subtype(%' THEN CONTINUE; END IF;
 groups:='df_role_admin,df_role_manager';
 IF entry::text LIKE 'service_step(%' THEN groups:=groups||',df_role_mechanic';
 ELSIF entry::text NOT LIKE 'schedule_job(%' THEN groups:=groups||',df_role_agent'; END IF;
 EXECUTE format('GRANT EXECUTE ON FUNCTION %s TO %s',entry,groups);
 END LOOP;
END $$;
-- Only the owner and authenticated administrators may provision a registered account.
CREATE FUNCTION provision(account text, secret text) RETURNS void LANGUAGE plpgsql SECURITY DEFINER
 SET search_path=drive,pg_catalog AS $$
DECLARE r text; dbname text:='df_'||account;
BEGIN
 IF session_user<>(SELECT pg_get_userbyid(nspowner) FROM pg_namespace WHERE nspname='drive') AND staff() IS NULL THEN RAISE EXCEPTION 'DENIED'; END IF;
 IF octet_length(secret) NOT BETWEEN 10 AND 72 THEN RAISE EXCEPTION 'PASSWORD'; END IF;
 SELECT role INTO STRICT r FROM users WHERE username=account FOR UPDATE;
 IF NOT EXISTS(SELECT FROM pg_roles WHERE rolname=dbname) THEN
 EXECUTE format('CREATE ROLE %I LOGIN',dbname);
 EXECUTE format('GRANT %I TO %I','df_role_'||r,dbname);
 ELSIF NOT pg_has_role(current_user,dbname,'member') OR NOT pg_has_role(dbname,'df_role_'||r,'member') THEN
 RAISE EXCEPTION 'ROLE'; END IF;
 EXECUTE format('ALTER ROLE %I PASSWORD %L',dbname,secret);
 UPDATE users SET password_hash=public.crypt(secret,public.gen_salt('bf',12)) WHERE username=account;
END $$;
REVOKE ALL ON FUNCTION provision(text,text) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION provision(text,text) TO df_role_admin;
GRANT CREATE ON SCHEMA drive TO df_provision;
ALTER FUNCTION provision(text,text) OWNER TO df_provision;
REVOKE CREATE ON SCHEMA drive FROM df_provision;
CREATE FUNCTION toggle_user(account text, enabled_flag boolean) RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path=drive,pg_catalog AS $$
BEGIN
 IF staff() IS NULL OR 'df_'||account=session_user THEN RAISE EXCEPTION 'DENIED'; END IF;
 UPDATE users SET enabled=enabled_flag WHERE username=account;
 EXECUTE format('ALTER ROLE %I %s','df_'||account,CASE WHEN enabled_flag THEN 'LOGIN' ELSE 'NOLOGIN' END);
END $$;
REVOKE ALL ON FUNCTION toggle_user(text,boolean) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION toggle_user(text,boolean) TO df_role_admin;
GRANT CREATE ON SCHEMA drive TO df_provision;
ALTER FUNCTION toggle_user(text,boolean) OWNER TO df_provision;
REVOKE CREATE ON SCHEMA drive FROM df_provision;
REVOKE UPDATE(enabled) ON users FROM df_role_admin;
-- A disabled user cannot use transaction APIs or query data through the application.
COMMIT;
