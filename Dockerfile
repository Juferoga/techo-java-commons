FROM maven:3.9.16-eclipse-temurin-21 AS base
WORKDIR /workspace
COPY pom.xml ./

FROM base AS wrapper-generate
RUN mvn --batch-mode --no-transfer-progress \
    org.apache.maven.plugins:maven-wrapper-plugin:3.3.4:wrapper \
    -Dtype=only-script \
    -Dmaven=3.9.16 \
    -DdistributionSha256Sum=5af3b743dd8b876b5c45da33b676251e5f1687712644abb4ee519ca56e1d89ce

FROM scratch AS wrapper
COPY --from=wrapper-generate /workspace/mvnw /workspace/mvnw.cmd /
COPY --from=wrapper-generate /workspace/.mvn /.mvn

FROM base AS test
COPY src ./src
RUN mvn --batch-mode --no-transfer-progress verify

FROM test AS install
RUN mvn --batch-mode --no-transfer-progress install -DskipTests

FROM scratch AS repository
COPY --from=install /root/.m2/repository/co/techo /repository/co/techo
