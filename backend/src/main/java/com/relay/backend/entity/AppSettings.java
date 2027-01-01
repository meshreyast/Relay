package com.relay.backend.entity;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "relay")
public class AppSettings{
        @NotBlank
        private String dataSourceUrl;

        @NotBlank
        private String dataSourceUsername;

        @NotBlank
        private String applicationName;

        @NotBlank
        private String mockWorldUrl;

        @NotBlank
        private String apiToken;

    public String getDataSourceUrl() {
        return dataSourceUrl;
    }

    public void setDataSourceUrl(String dataSourceUrl) {
        this.dataSourceUrl = dataSourceUrl;
    }

    public String getDataSourceUsername() {
        return dataSourceUsername;
    }

    public void setDataSourceUsername(String dataSourceUsername) {
        this.dataSourceUsername = dataSourceUsername;
    }

    public String getApplicationName() {
        return applicationName;
    }

    public void setApplicationName(String applicationName) {
        this.applicationName = applicationName;
    }

    public String getMockWorldUrl() {
        return mockWorldUrl;
    }

    public void setMockWorldUrl(String mockWorldUrl) {
        this.mockWorldUrl = mockWorldUrl;
    }

    public String getApiToken() {
        return apiToken;
    }

    public void setApiToken(String apiToken) {
        this.apiToken = apiToken;
    }
}