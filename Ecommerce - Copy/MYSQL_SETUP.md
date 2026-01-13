# MySQL Database Setup Guide

## Prerequisites
1. Install MySQL Server (if not already installed)
   - Download from: https://dev.mysql.com/downloads/mysql/
   - Or use XAMPP/WAMP which includes MySQL

## Database Setup Steps

### Option 1: Using MySQL Command Line
1. Open MySQL command line or MySQL Workbench
2. Login to MySQL:
   ```sql
   mysql -u root -p
   ```
3. Create the database:
   ```sql
   CREATE DATABASE ecommerce;
   ```
4. Verify the database was created:
   ```sql
   SHOW DATABASES;
   ```

### Option 2: Using MySQL Workbench
1. Open MySQL Workbench
2. Connect to your MySQL server
3. Create a new schema named `ecommerce`
4. The application will automatically create tables on first run

## Configuration

The application is configured to:
- **Database Name**: `ecommerce`
- **Host**: `localhost`
- **Port**: `3306`
- **Username**: `root`
- **Password**: `vikshit`

### To Change Database Credentials

Edit `src/main/resources/application.properties`:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/ecommerce?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=your_username
spring.datasource.password=your_password
```

## Important Notes

1. **Auto-create Database**: The connection string includes `createDatabaseIfNotExist=true`, so the database will be created automatically if it doesn't exist.

2. **Table Creation**: With `spring.jpa.hibernate.ddl-auto=update`, tables will be:
   - Created automatically on first run
   - Updated if schema changes (preserving existing data)

3. **Data Initialization**: Sample products will be automatically added on first run if the database is empty.

## Troubleshooting

### Connection Refused Error
- Make sure MySQL server is running
- Check if MySQL is running on port 3306
- Verify username and password are correct

### Access Denied Error
- Check MySQL user permissions
- Make sure the user has CREATE DATABASE privilege
- Try resetting MySQL root password if needed

### Timezone Issues
- The connection string includes `serverTimezone=UTC` to avoid timezone issues
- If you still have issues, set your MySQL timezone: `SET GLOBAL time_zone = '+00:00';`

## Testing the Connection

After starting the application, you should see:
- Hibernate creating tables in the console
- "Started EcommerceApplication" message
- No database connection errors

If you see errors, check:
1. MySQL service is running
2. Database credentials are correct
3. Port 3306 is not blocked by firewall

