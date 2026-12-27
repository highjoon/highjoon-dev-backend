# 자바 21 JRE 알파인 이미지
FROM eclipse-temurin:21-jre-alpine AS extract
WORKDIR /build
COPY build/libs/*.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --destination extracted

# 자바 21 JRE 알파인 이미지
FROM eclipse-temurin:21-jre-alpine
# 비루트 유저 생성 (root 실행 방지)
RUN adduser -D appuser
# 이후 명령어 실행 기준 디렉터리
WORKDIR /app
COPY --from=extract /build/extracted/lib/ ./lib/
COPY --from=extract /build/extracted/app.jar ./app.jar
RUN java -XX:MaxRAMPercentage=75 -XX:ArchiveClassesAtExit=/app/app.jsa -XX:TieredStopAtLevel=1 -XX:+UseSerialGC \
    -Dspring.context.exit=onRefresh \
    -Dspring.datasource.url=jdbc:mysql://localhost:3306/training \
    -Dspring.flyway.enabled=false \
    -Dspring.jpa.hibernate.ddl-auto=none \
    -Dspring.jpa.database-platform=org.hibernate.dialect.MySQLDialect \
    -Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
    -jar /app/app.jar
# 8080 포트 사용을 문서화
EXPOSE 8080
# 유저 지정
USER appuser
# 컨테이너 시작 시 실행하는 명령어. 스프링 부트 앱 시작
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:SharedArchiveFile=/app/app.jsa", "-XX:TieredStopAtLevel=1", "-XX:+UseSerialGC", "-jar", "/app/app.jar"]
