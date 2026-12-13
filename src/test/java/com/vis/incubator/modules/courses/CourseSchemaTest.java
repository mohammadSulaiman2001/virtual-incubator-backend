package com.vis.incubator.modules.courses;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import java.sql.*;
import static org.assertj.core.api.Assertions.*;

class CourseSchemaTest {
    @Test
    void manualSchemaCreatesDefaultsForeignKeysAndUniqueConstraints() throws Exception {
        // H2's MySQL compatibility mode validates the additive script without touching the configured database.
        try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:course_manual_schema;MODE=MySQL", "sa", "");
             Statement sql = connection.createStatement()) {
            sql.execute("create table users (id bigint primary key)");
            sql.execute("create table staff_users (id bigint primary key)");
            sql.execute("insert into users values (1)");
            sql.execute("insert into staff_users values (1)");
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/manual/001_courses_mysql.sql"));
            sql.execute("insert into courses (id,title,slug,created_by_staff_user_id,created_at,updated_at) "
                    + "values (1,'Course','course',1,current_timestamp,current_timestamp)");
            try (ResultSet row = sql.executeQuery("select is_paid,price,currency,visibility_level from courses where id=1")) {
                assertThat(row.next()).isTrue();
                assertThat(row.getBoolean("is_paid")).isFalse();
                assertThat(row.getBigDecimal("price")).isEqualByComparingTo("0.00");
                assertThat(row.getString("currency")).isEqualTo("USD");
                assertThat(row.getString("visibility_level")).isEqualTo("PUBLIC");
            }
            assertThatThrownBy(() -> sql.execute("insert into courses (title,slug,created_by_user_id,created_by_staff_user_id,created_at,updated_at) "
                    + "values ('Invalid','invalid',1,1,current_timestamp,current_timestamp)"))
                    .isInstanceOf(SQLException.class);
            String grant = "insert into course_access_permissions (course_id,target_user_id,assigned_by_staff_user_id,assigned_at) values (1,1,1,current_timestamp)";
            sql.execute(grant);
            assertThatThrownBy(() -> sql.execute(grant)).isInstanceOf(SQLException.class);
            assertThatThrownBy(() -> sql.execute("insert into course_access_permissions (course_id,target_user_id,assigned_by_staff_user_id,assigned_at) values (1,999,1,current_timestamp)"))
                    .isInstanceOf(SQLException.class);
            String enrollment = "insert into user_course_enrollments (user_id,course_id,enrolled_at,last_accessed_at) values (1,1,current_timestamp,current_timestamp)";
            sql.execute(enrollment);
            assertThatThrownBy(() -> sql.execute(enrollment)).isInstanceOf(SQLException.class);
        }
    }
}
