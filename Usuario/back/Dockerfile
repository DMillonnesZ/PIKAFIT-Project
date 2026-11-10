# 1. Compilación. Las dependencias van en su propia capa: si solo cambia el código, no se vuelven a descargar.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B -DskipTests package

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
