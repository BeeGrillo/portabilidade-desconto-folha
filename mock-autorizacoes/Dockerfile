FROM node:22-alpine

ENV NODE_ENV=production
ENV PORT=3001

WORKDIR /app
COPY --chown=node:node server.cjs ./

USER node
EXPOSE 3001
CMD ["node", "server.cjs"]
