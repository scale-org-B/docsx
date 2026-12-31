package com.docsx;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Docsx - 文档比对服务
 * 支持 Word/PDF/Excel 在线比对，三方应用 iframe 集成
 *
 * @Author Cursor
 * @Date 2026-07-23
 * @Version 1.0
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class DocsxApplication {

    /** 服务端口，需与 application.yml 中的 server.port 保持一致 */
    private static final int SERVER_PORT = 8999;

    public static void main(String[] args) {
        initDirectories();
        releaseOccupiedPort(SERVER_PORT);
        SpringApplication.run(DocsxApplication.class, args);
    }

    /**
     * 检测指定端口是否被占用，若被占用则结束占用该端口的进程后重新启动。
     * 主要用于开发环境避免 "Port already in use" 启动失败，需在 Spring 绑定端口前调用。
     */
    private static void releaseOccupiedPort(int port) {
        try {
            List<String> pids = findPidsByPort(port);
            if (pids.isEmpty()) {
                System.out.println("[Docsx] 端口 " + port + " 未被占用，直接启动。");
                return;
            }
            for (String pid : pids) {
                if (isSelfPid(pid)) {
                    continue;
                }
                System.out.println("[Docsx] 端口 " + port + " 被进程 " + pid + " 占用，正在结束该进程...");
                killProcess(pid);
            }
            // 等待端口释放
            long deadline = System.currentTimeMillis() + 5000;
            while (!findPidsByPort(port).isEmpty() && System.currentTimeMillis() < deadline) {
                Thread.sleep(200);
            }
        } catch (Exception e) {
            System.err.println("[Docsx] 端口检测失败（不影响启动）: " + e.getMessage());
        }
    }

    /** 通过 netstat 查找占用指定端口的进程 PID（支持 Windows / Linux） */
    private static List<String> findPidsByPort(int port) throws Exception {
        List<String> pids = new ArrayList<>();
        String os = System.getProperty("os.name", "").toLowerCase();
        Process process;
        if (os.contains("win")) {
            process = new ProcessBuilder("netstat", "-ano").start();
        } else {
            process = new ProcessBuilder("netstat", "-tlnp").start();
        }
        Pattern pattern = Pattern.compile("[:.]" + port + "\\s+.*?(\\d+)\\s*$");
        try (BufferedReader br = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.contains(":" + port)) {
                    continue;
                }
                Matcher m = pattern.matcher(line.trim());
                if (m.find()) {
                    String pid = m.group(1);
                    if (!pid.equals("0")) {
                        pids.add(pid);
                    }
                }
            }
        }
        return pids;
    }

    /** 判断 PID 是否为当前进程，避免误杀自己 */
    private static boolean isSelfPid(String pid) {
        try {
            return Long.parseLong(pid) == ProcessHandle.current().pid();
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** 结束指定进程 */
    private static void killProcess(String pid) throws Exception {
        String os = System.getProperty("os.name", "").toLowerCase();
        List<String> cmd = new ArrayList<>();
        if (os.contains("win")) {
            cmd.add("taskkill");
            cmd.add("/F");
            cmd.add("/PID");
        } else {
            cmd.add("kill");
            cmd.add("-9");
        }
        cmd.add(pid);
        new ProcessBuilder(cmd).redirectErrorStream(true).start();
    }

    /**
     * 确保必要的目录存在（SQLite 需要 data 目录预先存在）
     */
    private static void initDirectories() {
        String dataDir = System.getenv("DOCSX_DATA_DIR");
        if (dataDir == null || dataDir.isEmpty()) {
            dataDir = "./data";
        }
        new File(dataDir).mkdirs();
        new File(dataDir + "/files").mkdirs();
        new File(dataDir + "/fonts").mkdirs();
    }
}
