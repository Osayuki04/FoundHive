# Lesson 20: how to turn the backend into an image: a sealed box with Java and our app inside,
# that runs the same on any server.
#
# Two stages, like baking: the first kitchen has every tool (the JDK, Maven) to build the jar; the
# second box only gets the finished cake (the jar and a small Java runtime). Smaller box, fewer tools
# for an attacker to use.

# ---- Stage 1: build ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /build
# Copy the Maven files first and download the libraries. Docker remembers ("caches") this step, so
# changing one .java file doesn't download everything again.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
# The tests already ran in GitHub Actions (they need Docker themselves), so skip them here.
RUN ./mvnw -B -q -DskipTests package && cp target/foundhive-backend-*.jar app.jar

# ---- Stage 2: run ----
# The poster (lesson 10) draws text, so Java needs fonts. This image already has them (fontconfig
# and DejaVu). Many smaller images (alpine, distroless) don't: if you ever switch, check the poster.
FROM eclipse-temurin:25-jre
# Never run as root: if someone broke into the app, they'd be a nobody, not the boss of the box.
RUN useradd --system --uid 10001 foundhive
USER foundhive
WORKDIR /app
COPY --from=build /build/app.jar app.jar
# 8080: the API (Caddy sends traffic here). 8081: health and metrics, never published to the internet.
EXPOSE 8080 8081
# Use up to 75% of the container's memory for Java. headless: draw images without a screen.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-Djava.awt.headless=true", "-jar", "app.jar"]
