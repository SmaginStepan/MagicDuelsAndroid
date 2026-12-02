# The PvP duel server (PVP.md). Build it first, then the image:
#   .\gradlew.bat -p server installDist
#   docker compose up -d --build        (in server/, next to this file)
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY build/install/pvp-server/ /app/
ENV PORT=8092 \
    DB_PATH=/data/pvp.db
VOLUME /data
EXPOSE 8092
CMD ["/app/bin/pvp-server"]
