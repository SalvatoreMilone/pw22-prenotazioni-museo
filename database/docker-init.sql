-- Create only the local Docker demo account after schema and seed initialization.
CREATE USER 'pw22_app'@'%' IDENTIFIED BY 'pw22_demo_app';
GRANT SELECT, UPDATE ON pw22_demo.visit_slot TO 'pw22_app'@'%';
GRANT SELECT, INSERT, DELETE ON pw22_demo.booking TO 'pw22_app'@'%';
