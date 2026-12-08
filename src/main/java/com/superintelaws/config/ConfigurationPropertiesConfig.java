package com.superintelaws.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AwsResourceProperties.class)
public class ConfigurationPropertiesConfig { }
