#!/bin/bash

# WhatsApp Clone - Setup Script

echo "🚀 Configurando o projeto WhatsApp Clone..."

# Verifica se o Android SDK está instalado
if ! command -v adb &> /dev/null; then
    echo "❌ Android SDK não encontrado. Por favor, instale o Android Studio primeiro."
    exit 1
fi

echo "✅ Android SDK encontrado"

# Limpa e rebuilda o projeto
echo "🧹 Limpando projeto..."
./gradlew clean

echo "🔨 Buildando projeto..."
./gradlew build

if [ $? -eq 0 ]; then
    echo "✅ Build concluído com sucesso!"
    echo ""
    echo "📱 Para executar o app:"
    echo "   1. Conecte um dispositivo Android ou inicie um emulador"
    echo "   2. Execute: ./gradlew installDebug"
    echo "   3. Ou abra o projeto no Android Studio e execute"
    echo ""
    echo "🔧 Configurações necessárias:"
    echo "   1. Configure o Firebase no console: https://console.firebase.google.com/"
    echo "   2. Ative Authentication > Phone"
    echo "   3. Configure Realtime Database"
    echo "   4. Verifique se o google-services.json está correto"
    echo ""
    echo "🎉 Setup concluído! O projeto está pronto para uso."
else
    echo "❌ Erro no build. Verifique as dependências e configurações."
    exit 1
fi
