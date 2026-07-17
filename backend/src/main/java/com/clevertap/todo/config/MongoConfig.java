package com.clevertap.todo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

/**
 * Enables Mongo mapping infrastructure. Indexes are declared on {@code Todo}
 * and auto-created when {@code spring.data.mongodb.auto-index-creation=true}.
 */
@Configuration
@EnableMongoAuditing
public class MongoConfig {
}
