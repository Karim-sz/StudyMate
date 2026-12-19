# Gemini Setup (for all team members)

The AI Assistant needs a Gemini API key. The key is NEVER committed to GitHub.

## Setup
1. Go to https://aistudio.google.com/apikey and create an API key.
2. Open `local.properties` in the project root (create it if missing).
3. Add this line (no quotes, no spaces around `=`):
   GEMINI_API_KEY=your_key_here
4. Sync Gradle, then Build > Assemble Project.

## Notes
- `local.properties` is ignored by Git. Check with: `git status` (it must not be listed).
- Model: `gemini-3.5-flash-lite`. The 2.5 models return 404 for new projects.
- If the key is missing, `LlmClient` throws `LlmException` with a clear message.

## Contract for teammates
- `LlmClient().parseCommand(message)` is a suspend function. Call it from a coroutine.
- Wrap it in `try/catch (e: LlmException)` and show `e.message` in the chat.
- Possible actions: ADD, EDIT, COMPLETE, DELETE, UNKNOWN.
- The client does not validate. The handler must reject UNKNOWN, a missing taskId for
  EDIT/COMPLETE/DELETE, and a missing title for ADD.
- Tests: use `LlmClient.parseCommandJson(text)` (no network). Mock `LlmClient` for the rest.