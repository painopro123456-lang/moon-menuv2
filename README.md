# Moon AI — Minecraft 26.2 Fabric

Moon AI replaces the former Moon Menu module/HUD interface with an in-game AI chat assistant.

## Use
- Install `Moon-AI-2.4.jar` into the Minecraft 26.2 Fabric mods folder.
- Launch Minecraft with Fabric Loader 0.20.1+ and Fabric API for 26.2.
- Press **Right Shift** to open Moon AI.
- Choose **Settings**, enter an OpenAI API key, and save.
- Set a model ID available to the API account. The default is `gpt-6.3-astra`.
- Turn web search on or off in Settings.

## Features
- In-game chat screen and conversation sidebar
- Streaming responses from the OpenAI Responses API
- Reasoning effort set to high
- Optional built-in web search
- Configurable model ID
- Conversation history stored locally
- Runs network requests away from the Minecraft render thread
- No third-party runtime libraries added

## Local data and API usage
Settings are stored in `.minecraft/config/moon-ai.json`; conversation history is stored in `.minecraft/config/moon-ai-history.json`. The API key is stored locally in the settings file, so do not share that file or upload it publicly. Alternatively, set the `MOON_AI_API_KEY` environment variable; it takes priority over the saved key.

OpenAI API access and billing are separate from a ChatGPT subscription. API calls, output tokens, and optional web-search calls can incur charges. An adult may need to help with the API account and billing setup. Check the provider's current pricing before using the flagship model.

## Build
Requires Java 25 and Gradle 9.8:
```bash
gradle build
```
The remapped mod JAR is written to `build/libs/Moon-AI-2.4.jar`.
GitHub Actions builds the JAR on pushes to `main` and publishes it as a prerelease asset tagged `moon-ai-latest`.

## Notes
This is an API-powered client, not a local model. Internet access is required while chatting. The configured model determines answer quality and availability; this project does not claim identical behavior to Claude. Image/file uploads and voice are not included in this initial in-game version.
