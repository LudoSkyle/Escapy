import { describe, expect, test } from "vitest";
import * as functions from "../src/index";

describe("the functions deployed", () => {
  test("every function runs in europe-west1, next to the database", () => {
    // Given
    const endpoints = Object.entries(functions).map(([name, value]) => ({
      name,
      region: (value as { __endpoint?: { region?: string[] } }).__endpoint?.region,
    }));

    // Then
    expect(endpoints.length).toBe(10);
    for (const endpoint of endpoints) {
      expect(endpoint).toEqual({ name: endpoint.name, region: ["europe-west1"] });
    }
  });
});
