# syntax=docker/dockerfile:1
#
# WildFly 26.1.3.Final on Java 8 with both SST Hub deployments.
# Build context: repository root (docker compose sets it).

########## Stage 1: build both WARs on JDK 8 ##########
FROM maven:3.9.9-eclipse-temurin-8 AS build

ARG MYSQL_CONNECTOR_VERSION=8.4.0

WORKDIR /workspace
COPY pom.xml ./
COPY legacy-soap-provider ./legacy-soap-provider
COPY backend ./backend

# The ~/.m2 cache mount keeps downloaded dependencies between builds.
# Tests run in `./mvnw verify` and CI; the image build only packages.
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q package -DskipTests \
 && mvn -B -q org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy \
        -Dartifact=com.mysql:mysql-connector-j:${MYSQL_CONNECTOR_VERSION} \
        -DoutputDirectory=/workspace/drivers \
 && mv /workspace/drivers/mysql-connector-j-${MYSQL_CONNECTOR_VERSION}.jar /workspace/drivers/mysql-connector-j.jar

########## Stage 2: WildFly runtime on Java 8 ##########
FROM eclipse-temurin:8-jdk

ARG WILDFLY_VERSION=26.1.3.Final
# SHA-256 of the official release tarball (its published SHA-1 is b9f52ba41df890e09bb141d72947d2510caf758c).
ARG WILDFLY_SHA256=aadd317c62616f6b5735ae92151d06c1f03c46eba448958d982c61f02528ae59

# C.UTF-8 makes UTF-8 the JVM default encoding (Java 8 derives it from the locale).
ENV JBOSS_HOME=/opt/jboss/wildfly \
    LAUNCH_JBOSS_IN_BACKGROUND=true \
    LANG=C.UTF-8 \
    LC_ALL=C.UTF-8

RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && groupadd --system jboss \
 && useradd --system --gid jboss --home-dir /opt/jboss --shell /usr/sbin/nologin jboss \
 && curl -fsSL -o /tmp/wildfly.tar.gz \
        https://github.com/wildfly/wildfly/releases/download/${WILDFLY_VERSION}/wildfly-${WILDFLY_VERSION}.tar.gz \
 && echo "${WILDFLY_SHA256}  /tmp/wildfly.tar.gz" | sha256sum -c - \
 && mkdir -p /opt/jboss \
 && tar -xzf /tmp/wildfly.tar.gz -C /opt/jboss \
 && mv /opt/jboss/wildfly-${WILDFLY_VERSION} ${JBOSS_HOME} \
 && rm /tmp/wildfly.tar.gz \
 && chown -R jboss:jboss /opt/jboss

USER jboss

# Server configuration as code: driver module + datasource, applied offline.
COPY --from=build --chown=jboss:jboss /workspace/drivers/mysql-connector-j.jar /tmp/mysql-connector-j.jar
COPY --chown=jboss:jboss docker/wildfly/configure.cli /tmp/configure.cli
RUN ${JBOSS_HOME}/bin/jboss-cli.sh --file=/tmp/configure.cli \
 && rm -rf /tmp/configure.cli /tmp/mysql-connector-j.jar \
           ${JBOSS_HOME}/standalone/configuration/standalone_xml_history \
           ${JBOSS_HOME}/standalone/data ${JBOSS_HOME}/standalone/log ${JBOSS_HOME}/standalone/tmp

COPY --from=build --chown=jboss:jboss /workspace/legacy-soap-provider/target/legacy-soap-provider.war ${JBOSS_HOME}/standalone/deployments/
COPY --from=build --chown=jboss:jboss /workspace/backend/target/sst-hub-backend.war ${JBOSS_HOME}/standalone/deployments/

EXPOSE 8080

# Bind the public interface to all addresses; the management interface stays on localhost.
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0"]
