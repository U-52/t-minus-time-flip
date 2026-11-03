import { describe, it, expect } from "vitest";
import { formatTime } from "@/lib/format-time";

describe("formatTime", () => {
  it("shows T- before zero", () => expect(formatTime(180000)).toBe("T-00:03:00.00"));
  it("shows T+ at zero", () => expect(formatTime(0)).toBe("T+00:00:00.00"));
  it("counts up after zero", () => expect(formatTime(-3723450)).toBe("T+01:02:03.45"));
});
