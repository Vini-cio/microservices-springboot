# Una sola imagen para los cuatro servicios: el argumento MODULO elige cuál se compila.
#   docker build --build-arg MODULO=catalogo-service -t tienda/catalogo .

FROM eclipse-temurin:21-jdk AS compilacion
WORKDIR /src
COPY . .
ARG MODULO
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -q -pl "${MODULO}" -am package -DskipTests \
    && cp "${MODULO}/target/${MODULO}.jar" /app.jar

FROM eclipse-temurin:21-jre
RUN useradd --system --no-create-home app
USER app
WORKDIR /app
COPY --from=compilacion /app.jar app.jar
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
