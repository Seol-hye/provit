package com.provit.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

/** PostgreSQL을 설치하지 않은 PC에서 라이브러리에 포함된 PostgreSQL을 실행한다. (local 프로필과 테스트 전용) */
public class LocalPostgres implements AutoCloseable {

    private final EmbeddedPostgres server;
    private final int port;

    /** dataDirectory가 null이면 임시 폴더를 사용하고 종료할 때 지운다. port가 0이면 비어 있는 포트를 사용한다. */
    public LocalPostgres(Path dataDirectory, int port) throws IOException {
        Integer runningPort = dataDirectory == null ? null : runningPort(dataDirectory);
        if (runningPort != null) {
            server = null;
            this.port = runningPort;
            return;
        }
        var builder = EmbeddedPostgres.builder()
                .setPort(port)
                .setPGStartupWait(Duration.ofSeconds(60))
                // PC의 언어 설정과 관계없이 같은 순서로 정렬
                .setLocaleConfig("locale", "C");
        if (dataDirectory != null) {
            Files.createDirectories(dataDirectory);
            builder.setDataDirectory(dataDirectory).setCleanDataDirectory(false)
                    // 라이브러리 기본값(off)은 PC가 갑자기 꺼지면 데이터가 손상될 수 있다.
                    .setServerConfig("fsync", "on")
                    .setServerConfig("full_page_writes", "on");
        }
        server = builder.start();
        this.port = server.getPort();
    }

    public String url(String database) {
        return "jdbc:postgresql://localhost:" + port + "/" + database;
    }

    /** 이전 서버가 강제 종료되어 PostgreSQL만 남아 있으면 그 포트를 반환한다. */
    private static Integer runningPort(Path dataDirectory) throws IOException {
        Path pidFile = dataDirectory.resolve("postmaster.pid");
        if (!Files.exists(pidFile)) {
            return null;
        }
        List<String> lines = Files.readAllLines(pidFile);
        if (lines.size() < 4) {
            return null;
        }
        int port = Integer.parseInt(lines.get(3).trim());
        try (var connection = DriverManager.getConnection("jdbc:postgresql://localhost:" + port + "/postgres", "postgres", "")) {
            return port;
        } catch (SQLException exception) {
            return null;
        }
    }

    @Override
    public void close() throws IOException {
        if (server != null) {
            server.close();
        }
    }
}
