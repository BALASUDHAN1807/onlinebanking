FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY database database
COPY src src
RUN mvn -B -q package

FROM tomcat:10.1-jre17-temurin
# Lets Tomcat's own settings read environment variables
ENV PORT=8080 \
    CATALINA_OPTS="-Dorg.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource -XX:TieredStopAtLevel=1 -XX:+UseSerialGC"
# Listen on $PORT, trust the host's proxy for the visitor's address and HTTPS,
# and stop the built-in error page from showing Tomcat's version and stack traces
RUN sed -i \
      -e 's#port="8005" shutdown="SHUTDOWN"#port="-1" shutdown="SHUTDOWN"#' \
      -e 's#<Connector port="8080"#<Connector port="${PORT}"#' \
      -e 's#</Host>#<Valve className="org.apache.catalina.valves.RemoteIpValve" protocolHeader="x-forwarded-proto"/><Valve className="org.apache.catalina.valves.ErrorReportValve" showReport="false" showServerInfo="false"/></Host>#' \
      conf/server.xml
COPY docker/kdbank.xml conf/Catalina/localhost/kdbank.xml
COPY docker/ROOT webapps/ROOT
COPY docker/start.sh /start.sh
COPY --from=build /app/target/kdbank/WEB-INF/lib/mysql-connector-j-*.jar /app/target/kdbank/WEB-INF/lib/postgresql-*.jar lib/
COPY --from=build /app/target/kdbank.war webapps/kdbank.war
EXPOSE 8080
CMD ["/start.sh"]
