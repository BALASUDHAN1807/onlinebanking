FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q package

FROM tomcat:10.1-jdk17-temurin
# Stop Tomcat's built-in error page from showing its version and stack traces
RUN sed -i 's#</Host>#<Valve className="org.apache.catalina.valves.ErrorReportValve" showReport="false" showServerInfo="false"/></Host>#' conf/server.xml
COPY --from=build /app/target/kdbank.war /usr/local/tomcat/webapps/kdbank.war
EXPOSE 8080
