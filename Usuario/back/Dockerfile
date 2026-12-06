# syntax=docker/dockerfile:1
# 1. Compilación. Las dependencias se guardan en una caché de Docker (/root/.m2): si la descarga se corta, el
# siguiente intento continúa donde quedó, y si solo cambia el código no se vuelven a descargar.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
# Reintenta las descargas que fallan por la red
ENV MAVEN_ARGS="-B -q -Daether.connector.http.retryHandler.count=5 -Dmaven.wagon.http.retryHandler.count=5"
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw dependency:go-offline
COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -DskipTests package

# 2. Ejecución: solo el JRE y el .jar, con un usuario sin privilegios (igual en local y en el servidor EC2)
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system pikafit && useradd --system --gid pikafit --no-create-home pikafit
COPY --from=build /workspace/target/*.jar app.jar
USER pikafit
EXPOSE 8080
# Usa como máximo el 75 % de la memoria del contenedor (el servidor puede ser chico)
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
