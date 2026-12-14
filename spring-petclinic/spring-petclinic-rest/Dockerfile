# Use an official Maven + Eclipse Temurin OpenJDK 17 image
FROM maven:3.9-eclipse-temurin-17

# Set the working directory to /app
WORKDIR /app

# Copy the current directory contents into the container at /app
COPY . /app/

# Build the application JAR
RUN mvn clean install -Dmaven.test.skip=true

# Expose the port the app runs on
EXPOSE 9966

# Run the application when the container launches
CMD ["java", "-jar", "target/spring-petclinic-rest-3.0.2.jar"]
