# Runtime image only. CI runs `./gradlew :backend:installDist` first and builds this
# with backend/ as the context, so the image never needs Gradle or the Android SDK.
FROM eclipse-temurin:21-jre-noble

RUN groupadd --system app && useradd --system --gid app --home-dir /app app
WORKDIR /app
COPY --chown=app:app build/install/backend/ /app/

USER app
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["/app/bin/backend"]
