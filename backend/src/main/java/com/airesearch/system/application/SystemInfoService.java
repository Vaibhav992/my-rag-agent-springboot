package com.airesearch.system.application;

import com.airesearch.common.config.AppProperties;
import java.time.Clock;
import java.util.Optional;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Service;

@Service
public class SystemInfoService {

    private static final String UNPACKAGED_VERSION = "development";

    private final AppProperties properties;
    private final Optional<BuildProperties> buildProperties;
    private final Clock clock;

    SystemInfoService(AppProperties properties, Optional<BuildProperties> buildProperties, Clock clock) {
        this.properties = properties;
        this.buildProperties = buildProperties;
        this.clock = clock;
    }

    public SystemInfo currentInfo() {
        return new SystemInfo(
                properties.name(),
                properties.environment(),
                buildProperties.map(BuildProperties::getVersion).orElse(UNPACKAGED_VERSION),
                buildProperties.map(BuildProperties::getTime).orElse(null),
                clock.instant());
    }
}
