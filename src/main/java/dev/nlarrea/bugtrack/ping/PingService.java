package dev.nlarrea.bugtrack.ping;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class PingService {

    private final JdbcClient jdbcClient;

    public PingService(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public PingResponse ping() {
        String database = jdbcClient.sql("SELECT current_database()")
                .query(String.class)
                .single();
        return new PingResponse("pong", database);
    }
}
