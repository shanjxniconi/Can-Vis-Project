/** @type {import('ts-jest').JestConfigWithTsJest} **/

export default {
	testEnvironment: "node",
	transform: {
		"^.+\.tsx?$": [
			"ts-jest", {
				tsconfig: './tsconfig.json'
			}
		],
	},
	moduleNameMapper: {
		"^app/lib/(.*)": "<rootDir>/app/lib/$1",
		"^client/(.*)": "<rootDir>/app/.client/$1",
		"^components/(.*)": "<rootDir>/app/components/$1",
		"^public/(.*)": "<rootDir>/app/public/$1",
		"^server/(.*)": "<rootDir>/app/.server/$1",
		"^types/(.*)": "<rootDir>/app/lib/types/$1",
	}
}