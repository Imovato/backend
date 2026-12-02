# ---------- stage 1: build ----------
FROM maven:3.9.6-eclipse-temurin-21 AS build

WORKDIR /app

# Copiar apenas o pom para aproveitar o cache do Maven
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline

# Copiar código restante
COPY . .

# Gerar o JAR (sem testes para agilizar)
RUN mvn -q clean package -DskipTests


# ---------- stage 2: runtime ----------
FROM eclipse-temurin:21-jre AS runtime

WORKDIR /app

# Copia o JAR final
COPY --from=build /app/target/*.jar app.jar

# PORT define a porta HTTP; padrão 8080 quando ausente
EXPOSE 8080

# Usuário não-root (uid/gid 1000, igual ao access point do EFS)
# (a imagem base já tem um usuário com uid/gid 1000, então usamos os ids direto)
RUN mkdir -p /data/uploads && chown 1000:1000 /data/uploads
USER 1000:1000

CMD ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar app.jar"]
