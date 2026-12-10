FROM eclipse-temurin:17-jdk

ENV DEBIAN_FRONTEND=noninteractive
ENV DISPLAY=:99

RUN apt-get update && apt-get install -y --no-install-recommends \
    xvfb \
    fluxbox \
    x11vnc \
    novnc \
    websockify \
    maven \
    ca-certificates \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Salin subfolder projek RentTracker
COPY RentTracker /app/RentTracker

# Build menggunakan pom.xml di dalam RentTracker
RUN mvn -q -f /app/RentTracker/pom.xml -DskipTests package

RUN printf '#!/bin/sh\n\
set -e\n\
if [ -n "$ILMU_API_KEY" ]; then\n\
  printf "api_key=%s\nmodel=%s\n" "$ILMU_API_KEY" "${ILMU_MODEL:-ilmu-glm-5.3}" > /app/RentTracker/config.txt\n\
fi\n\
mkdir -p /app/RentTracker/receipts\n\
Xvfb :99 -screen 0 1280x800x24 &\n\
sleep 1\n\
fluxbox &\n\
x11vnc -display :99 -nopw -listen localhost -xkb -forever -shared &\n\
websockify --web=/usr/share/novnc/ 8080 localhost:5900 &\n\
sleep 1\n\
cd /app/RentTracker && exec java -cp "/app/RentTracker/target/classes:/app/RentTracker/target/RentTracker-1.0-SNAPSHOT.jar" my.um.wix1002.rentTracker.MainApp\n' > /start.sh && chmod +x /start.sh

EXPOSE 8080
CMD ["/start.sh"]
