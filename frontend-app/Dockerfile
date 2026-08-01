FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .

# Where the server-side proxy in next.config.ts forwards /api/* to.
#
# This must be a build argument, not a runtime variable: `async rewrites()` is evaluated during
# `next build` and the destination is baked into routes-manifest.json. The standalone output does
# not ship next.config.ts, so nothing re-reads it at startup — set it at runtime and it is silently
# ignored, leaving every API call pointed at localhost inside the container.
ARG NEXT_PUBLIC_API_URL=http://localhost:8080
ENV NEXT_PUBLIC_API_URL=${NEXT_PUBLIC_API_URL}

ENV NEXT_TELEMETRY_DISABLED=1
RUN npm run build

FROM node:22-alpine AS runtime
WORKDIR /app
ENV NODE_ENV=production
ENV NEXT_TELEMETRY_DISABLED=1
COPY --from=build /app/.next/standalone ./
COPY --from=build /app/.next/static ./.next/static
COPY --from=build /app/public ./public
EXPOSE 3000
ENTRYPOINT ["node", "server.js"]
