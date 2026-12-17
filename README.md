# AI — Windows desktop assistant

This repository is a standalone Windows desktop chatbot. The former Minecraft mod-menu project is preserved on the branch \`backup-before-moon-ai-2026-12-17\`.

## Features
- Windows desktop interface with conversation sidebar and local chat history
- OpenAI Responses API with streamed answers
- GPT-6.3 Astra selected by default
- Maximum reasoning effort by default
- Optional built-in web search
- Attach and analyze images, PDFs, and text/code files
- Stop an in-progress answer
- API key encrypted with Electron safeStorage on Windows
- GitHub Actions builds a Windows installer

## Requirements
- Windows 10 or Windows 11, 64-bit
- Node.js 20 or newer to run from source
- An OpenAI API key and API access

API access and usage are billed separately from a ChatGPT subscription. A parent or guardian should help with API account setup and billing. The app does not include free API usage.

## Run from source
\`\`\`powershell
npm install
npm start
\`\`\`

Open Settings, enter your API key, and save. The app uses the configured model ID and reasoning effort.

## Build a Windows installer locally
\`\`\`powershell
npm install
npm run dist
\`\`\`

The installer is written to \`release/AI-Setup-1.0.0.exe\`.

## Security
The API key is encrypted with Electron \`safeStorage\` and kept in the local Windows user profile. It is never exposed to renderer JavaScript. Do not share the app's settings file or API key.

## Model
The default model ID is \`gpt-6.3-astra\`. It can be changed in Settings to another model available to the API account. This app uses the Responses API, configurable reasoning effort, and optional web search. It aims for strong frontier-model capability, but does not guarantee identical performance to Claude.

## Project history
The earlier Fabric 26.2 mod-menu project is preserved in the backup branch. The active \`main\` branch is the Windows AI desktop app.
