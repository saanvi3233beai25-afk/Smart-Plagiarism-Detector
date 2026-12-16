FROM eclipse-temurin:17-jdk

WORKDIR /app

COPY src ./src
COPY test ./test
COPY lib ./lib
COPY web ./web

RUN mkdir -p out data

RUN javac -cp "lib/*" -d out src/*.java test/*.java

EXPOSE 8080

CMD ["java", "-cp", "out:lib/*", "WebServer"]