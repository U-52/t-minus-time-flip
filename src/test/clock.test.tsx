import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { Clock } from "@/components/clock/Clock";

afterEach(() => { cleanup(); vi.restoreAllMocks(); localStorage.clear(); });

describe("floating clock", () => {
  it("keeps time entry available when a floating window is blocked", async () => {
    vi.spyOn(window, "open").mockReturnValue(null);
    render(<Clock />);
    fireEvent.click(screen.getByRole("button", { name: "5" }));
    fireEvent.click(screen.getByRole("button", { name: "Float" }));
    await screen.findByRole("alert");
    expect(screen.getByRole("button", { name: "5" })).toBeEnabled();
    expect(screen.getByRole("button", { name: "Float" })).toBeEnabled();
  });

  it("opens a separate clock from the entered five seconds and resets to those five seconds", async () => {
    const external = document.implementation.createHTMLDocument();
    const popup = { document: external, close: vi.fn(), addEventListener: vi.fn() };
    vi.spyOn(window, "open").mockReturnValue(popup as unknown as Window);
    render(<Clock />);
    fireEvent.click(screen.getByRole("button", { name: "5" }));
    fireEvent.click(screen.getByRole("button", { name: "Float" }));
    await screen.findByRole("button", { name: "Start" });
    expect(screen.getByRole("button", { name: "5" })).toBeVisible();
    expect(external.body.textContent).toBe("T-00:00:05.0");
    fireEvent.click(screen.getByRole("button", { name: "Start" }));
    await waitFor(() => expect(external.body.textContent).not.toBe("T-00:00:05.0"));
    const clock = external.body.querySelector('[role="button"]');
    if (!clock) throw new Error("Missing floating clock");
    fireEvent.click(clock);
    fireEvent.click(clock);
    expect(external.body.textContent).toBe("T-00:00:05.0");
    expect(screen.getByRole("button", { name: "Start" })).toBeVisible();
  });
});