# CityFix

Aplicação Android de participação cívica desenvolvida em **Kotlin** e **Jetpack Compose** no âmbito da unidade curricular de **Arquiteturas Móveis** (ISEC — Politécnico de Coimbra, 2026/2027).

Permite aos munícipes reportar ocorrências urbanas georreferenciadas e acompanhar a sua resolução em tempo real, enquanto os operadores municipais gerem o ciclo de vida completo de cada ocorrência.

---

## Funcionalidades principais

- **Três perfis de acesso:**
  - **Munícipe Anónimo:** consulta o *dashboard* de métricas e ocorrências públicas num raio de 10 km da Praça da República (Coimbra), com localização aproximada (`~110 m`) para proteção de privacidade.
  - **Munícipe Registado:** registo com validação de NIF e aprovação por operador, login com **MFA** (TOTP ou código OTP por email), criação de ocorrências com fotografia/vídeo, deteção de duplicados (`≤ 10 m`, formando ocorrências de grupo), chat em tempo real, deteção automática de impactos na via e reabertura até 5 dias após resolução.
  - **Operador Municipal (`@cm-coimbra.pt`):** aprovação/rejeição de munícipes, gestão de categorias, painel operacional com filtros, pedidos de informação, resolução com anexo de prova obrigatória e alertas de proximidade (`≤ 20 m`).
- **Suporte *offline-first*:** leitura em cache (`JsonCache`) e fila persistente em segundo plano via `WorkManager` (`UploadWorker` para novas ocorrências/anexos e `OperatorActionWorker` para iniciar trabalhos e resolver com prova).
- **Notificações e sensores em segundo plano:** `RealtimeService` (WebSocket + *polling* de reserva) para alertas de estado, mensagens e proximidade; `ProximityService` para deteção contínua de raio `20 m` (com histerese de saída a `25 m`); `ImpactDetector` com acelerómetro linear; e `ClosureReminderWorker` para lembrete 24 h antes do fecho automático.
- **UI adaptativa e bilingue:** disponível em **Português** e **Inglês**, com suporte completo a *Portrait* e *Landscape* (*NavigationRail* e painéis duplos).

---

## Arquitetura e Tecnologias

- **UI:** Kotlin 2.2, Jetpack Compose, Material 3, Navigation Compose *type-safe* (`@Serializable`)
- **Arquitetura:** MVVM com ecrãs *stateless/stateful* e `StateFlow`
- **Backend:** Supabase (`supabase-kt` — Auth, PostgREST com *Row Level Security*, Storage, Realtime, RPCs e *triggers*)
- **Mapas e Média:** `osmdroid`, Coil 3, Media3 ExoPlayer
- **Segundo plano e Sensores:** WorkManager, Foreground Services, Fused Location (`play-services-location`), `SensorManager`

```text
CityFix/app/src/main/java/pt/isec/a2024152576/cityfix/
├── model/       # DTOs @Serializable e enums
├── data/        # Repositórios (Auth, Incident, Category, Media, Location), JsonCache, UploadQueue
├── services/    # ProximityService, RealtimeService, RealtimeNotifier, ImpactDetector
├── workers/     # UploadWorker, OperatorActionWorker, ClosureReminderWorker
├── utils/       # Validators, GeoUtils, ImageUtils, FileUtils, TimeUtils, NotificationHelper
├── viewModel/   # ViewModels por ecrã e gestão de sessão
└── ui/          # CityFixRoot, grafos de navegação, componentes e ecrãs Compose
```

---

## Como executar

### Pré-requisitos
- **Android Studio** (versão recente com AGP / Gradle JDK 17+)
- **Android SDK** (`minSdk 24`, `targetSdk 37`)

### Passos
1. Clonar o repositório:
   ```bash
   git clone https://github.com/Rafael-Marques-960/CityFix-AMOV.git
   ```
2. Abrir a pasta **`CityFix/`** no Android Studio.
3. *(Opcional)* Para apontar para o teu próprio projeto Supabase, cria ou edita `CityFix/local.properties`:
   ```properties
   SUPABASE_URL=https://<id-do-projeto>.supabase.co
   SUPABASE_ANON_KEY=<chave-anon-publica>
   ```
4. Sincronizar o Gradle e executar a configuração **`app`** num emulador ou dispositivo Android.

### Testes unitários
```bash
cd CityFix
./gradlew testDebugUnitTest
```

---

## Autores
- **Rafael Tavares Marques** (`2024143044`)
- **Diogo Filipe da Silva Pinto** (`2024152576`)
