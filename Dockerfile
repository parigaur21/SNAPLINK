# Stage 1: Build the application
FROM maven:3.9.8-eclipse-temurin-21-alpine AS builder
WORKDIR /build

# Copy pom.xml and resolve dependencies (enables caching)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and build package
COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Create execution environment
FROM eclipse-temurin:21.0.4_7-jre-alpine
WORKDIR /app

# Copy built artifact from builder
COPY --from=builder /build/target/snaplink-backend-*.jar app.jar

RUN addgroup -S app && adduser -S app -G app
USER app

# Expose server port
EXPOSE 8080

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]
