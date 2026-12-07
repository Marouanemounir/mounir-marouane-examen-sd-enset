FROM eclipse-temurin:21-jre
WORKDIR /app
# Le jar est produit en amont par "mvn package" (en local ou dans le pipeline CI)
COPY target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
