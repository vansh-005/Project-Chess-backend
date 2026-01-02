FROM eclipse-temurin:21-jre

WORKDIR /app

# Install tools needed to fetch and extract stockfish
RUN apt-get update && \
    apt-get install -y wget tar && \
    rm -rf /var/lib/apt/lists/*

# Download and install Stockfish (Linux AVX2)
WORKDIR /opt/stockfish
RUN wget https://github.com/official-stockfish/Stockfish/releases/latest/download/stockfish-ubuntu-x86-64-avx2.tar && \
    tar -xf stockfish-ubuntu-x86-64-avx2.tar && \
       mv stockfish/stockfish-ubuntu-x86-64-avx2 /opt/stockfish/stockfish-bin && \
        chmod +x /opt/stockfish/stockfish-bin && \
        rm -rf stockfish stockfish-ubuntu-x86-64-avx2.tar

# Back to app directory
WORKDIR /app

# Copy Spring Boot jar
COPY target/*.jar app.jar

# EngineService port
EXPOSE 8083

# Engine binary path (configurable)
ENV ENGINE_BINARY_PATH=/opt/stockfish/stockfish-bin

ENTRYPOINT ["java","-jar","app.jar"]
