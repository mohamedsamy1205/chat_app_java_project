package com.websocket.websocket.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

@Configuration
public class CloudinaryConfiguration {

    @Bean
    public Cloudinary cloudinary() {
        return new Cloudinary(ObjectUtils.asMap(
                "cloud_name", "dap2lq7ln",
                "api_key", "496286461277649",
                "api_secret", "BrYDqkxAvd-I14uoZ1mZh6RojgU",
                "secure", true));
    }
}
