FROM maven:3.9.16-eclipse-temurin-21 AS wrapper-generate
WORKDIR /app
COPY pom.xml ./
RUN mvn --batch-mode --no-transfer-progress --non-recursive \
    org.apache.maven.plugins:maven-wrapper-plugin:3.3.4:wrapper \
    -Dtype=only-script \
    -Dmaven=3.9.16 \
    -DdistributionSha256Sum=5af3b743dd8b876b5c45da33b676251e5f1687712644abb4ee519ca56e1d89ce

FROM scratch AS wrapper
COPY --from=wrapper-generate /app/mvnw /app/mvnw.cmd /
COPY --from=wrapper-generate /app/.mvn /.mvn

FROM maven:3.9.16-eclipse-temurin-21 AS commons-repository
WORKDIR /commons
COPY --from=commons pom.xml ./
COPY --from=commons src/main ./src/main
RUN mvn --batch-mode --no-transfer-progress -Dmaven.repo.local=/repository -Dmaven.test.skip=true install

FROM maven:3.9.16-eclipse-temurin-21 AS dependencies
WORKDIR /app
COPY --from=commons-repository /repository/co/techo /root/.m2/repository/co/techo
COPY pom.xml ./
RUN mvn --batch-mode --no-transfer-progress quarkus:go-offline

FROM dependencies AS build
COPY config ./config
COPY src ./src

FROM build AS test
RUN mvn --batch-mode --no-transfer-progress verify

FROM build AS package
RUN mvn --batch-mode --no-transfer-progress package -DskipTests

FROM eclipse-temurin:21.0.13_9-jre-alpine AS runtime
RUN addgroup -S -g 10001 techo \
    && adduser -S -D -H -u 10001 -G techo techo
WORKDIR /app
COPY --from=package /app/target/quarkus-app/lib ./lib
COPY --from=package /app/target/quarkus-app/app ./app
COPY --from=package /app/target/quarkus-app/quarkus ./quarkus
COPY --from=package /app/target/quarkus-app/quarkus-run.jar ./
COPY --from=package /app/config/rutas.json /opt/techo/rutas.json
ENV TZ=America/Bogota \
    PORT=8201 \
    EVENT_ROUTES_FILE=/opt/techo/rutas.json \
    JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=70
USER 10001:10001
EXPOSE 8201
ENTRYPOINT ["java", "-jar", "quarkus-run.jar"]
