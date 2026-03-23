package dev.cheng.githubapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class GithubAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(GithubAppApplication.class, args);
    }

}
