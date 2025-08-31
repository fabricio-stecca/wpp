# WhatsApp Clone - Chat App

Este é um aplicativo de chat desenvolvido em Kotlin usando Jetpack Compose e Firebase, que implementa autenticação por número de telefone e recursos de chat em tempo real.

## Funcionalidades Implementadas

### 1. Autenticação por Email
- Criação de conta com email, senha, nome e telefone
- Login com email e senha
- Recuperação de senha via email
- Integração com Firebase Auth

### 2. Chat em Tempo Real
- Envio e recebimento de mensagens em tempo real
- Sincronização usando Firebase Realtime Database
- Status de mensagens (enviada, entregue, lida)

### 3. Interface de Chat
- Lista de conversas
- Interface de chat com bolhas de mensagem
- Busca em conversas e mensagens
- Mensagens fixadas

### 4. Recursos Adicionais
- Busca por palavra-chave nas mensagens
- Funcionalidade de fixar/desfixar mensagens
- Interface Material Design 3

## Configuração do Projeto

### 1. Pré-requisitos
- Android Studio Arctic Fox ou superior
- Kotlin 1.9.0 ou superior
- SDK mínimo: API 24 (Android 7.0)

### 2. Configuração do Firebase

1. Crie um projeto no [Firebase Console](https://console.firebase.google.com/)
2. Adicione um app Android ao projeto
3. Configure o Firebase Authentication:
   - Vá para Authentication > Sign-in method
   - Ative o provedor "Email/Password"
4. Configure o Realtime Database:
   - Vá para Realtime Database > Create database
   - Escolha as regras de segurança apropriadas

### 3. Arquivo google-services.json
O arquivo `google-services.json` já foi configurado com as credenciais do projeto. Certifique-se de que:
- O `package_name` está correto: `com.example.wpp`
- As chaves da API estão válidas

### 4. Estrutura do Projeto

```
app/
├── src/main/java/com/example/wpp/
│   ├── data/
│   │   ├── model/          # Modelos de dados
│   │   └── repository/     # Repositórios Firebase
│   ├── di/                 # Injeção de dependência (Hilt)
│   ├── navigation/         # Sistema de navegação
│   ├── ui/
│   │   ├── auth/          # Telas de autenticação
│   │   ├── chat/          # Telas de chat
│   │   └── theme/         # Tema da aplicação
│   ├── MainActivity.kt    # Activity principal
│   └── WppApplication.kt  # Application class
```

### 5. Dependências Principais

- **Jetpack Compose**: Interface de usuário
- **Firebase Auth**: Autenticação por telefone
- **Firebase Realtime Database**: Chat em tempo real
- **Hilt**: Injeção de dependência
- **Navigation Compose**: Navegação
- **Material3**: Design system

## Como Executar

1. Clone o repositório
2. Abra o projeto no Android Studio
3. Sincronize o projeto com Gradle
4. Execute o aplicativo em um dispositivo ou emulador

## Estrutura de Dados Firebase

### Usuários (`/users/{userId}`)
```json
{
  "id": "string",
  "email": "string",
  "phoneNumber": "string",
  "name": "string",
  "profileImageUrl": "string",
  "status": "string",
  "isOnline": "boolean",
  "lastSeen": "timestamp"
}
```

### Chats (`/chats/{chatId}`)
```json
{
  "id": "string",
  "participants": ["userId1", "userId2"],
  "isGroup": "boolean",
  "groupName": "string",
  "lastMessage": "string",
  "lastMessageTime": "timestamp",
  "lastMessageSenderId": "string",
  "createdAt": "timestamp"
}
```

### Mensagens (`/messages/{chatId}/{messageId}`)
```json
{
  "id": "string",
  "chatId": "string",
  "senderId": "string",
  "senderName": "string",
  "content": "string",
  "timestamp": "timestamp",
  "messageType": "TEXT|IMAGE|VIDEO|AUDIO|FILE",
  "status": "SENDING|SENT|DELIVERED|READ",
  "isPinned": "boolean"
}
```

## Próximos Passos

### Funcionalidades Planejadas
1. **Envio de Mídia**: Imagens, vídeos, áudios
2. **Grupos**: Criação e gerenciamento de grupos
3. **Notificações Push**: Firebase Cloud Messaging
4. **Status Online**: Indicadores de presença
5. **Criptografia**: Segurança das mensagens
6. **Perfil do Usuário**: Edição de informações
7. **Contatos**: Sincronização e gerenciamento

### Melhorias Técnicas
1. **Testes**: Unit tests e UI tests
2. **Offline Support**: Cache local
3. **Performance**: Paginação de mensagens
4. **Acessibilidade**: Melhorias de acessibilidade
5. **CI/CD**: Pipeline de deploy automatizado

## Licença

Este projeto é desenvolvido para fins educacionais e demonstrativos.
