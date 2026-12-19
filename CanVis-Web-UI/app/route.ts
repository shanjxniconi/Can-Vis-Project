import { type RouteConfig } from "@react-router/dev/routes";
import dotenv from "dotenv";

import { CONFIG_DASHBOARD_DEV } from "app/routes/config/config.dev";

const context = dotenv.config({ path: "./.env" });

const env: string = (context.parsed ? context.parsed["NODE_ENV"] : null) || "development";
const app: string = (context.parsed ? context.parsed["NODE_APP"] : null) || "dashboard";

let config = CONFIG_DASHBOARD_DEV;

switch (env) {
	case "development": config = CONFIG_DASHBOARD_DEV; break;
}

console.info(`=== loading routes config :: env={$env}, app={$app} :: `);
export default config satisfies RouteConfig;
