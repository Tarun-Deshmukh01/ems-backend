CREATE TABLE ems_roles (name VARCHAR(20) PRIMARY KEY);
CREATE TABLE ems_permissions (name VARCHAR(50) PRIMARY KEY);
CREATE TABLE role_permissions (
    role_name VARCHAR(20) REFERENCES ems_roles(name),
    permission_name VARCHAR(50) REFERENCES ems_permissions(name),
    PRIMARY KEY (role_name, permission_name)
);
INSERT INTO ems_roles(name) VALUES ('ADMIN'), ('MANAGER'), ('EMPLOYEE'), ('ASSOCIATE');
ALTER TABLE ems_users ADD CONSTRAINT fk_user_role FOREIGN KEY (role) REFERENCES ems_roles(name);
INSERT INTO ems_permissions(name) VALUES
    ('MANAGE_USERS'), ('MANAGE_EMPLOYEES'), ('MANAGE_CATALOGS'), ('MANAGE_PAYROLL'),
    ('CORRECT_ATTENDANCE'), ('REVIEW_LEAVE'), ('PUBLISH_ANNOUNCEMENT'), ('READ_AUDIT');
INSERT INTO role_permissions(role_name, permission_name) SELECT 'ADMIN', name FROM ems_permissions;
INSERT INTO role_permissions(role_name, permission_name) VALUES ('MANAGER', 'REVIEW_LEAVE');
