import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { Clock } from "@/components/clock/Clock";

afterEach(() => { cleanup(); vi.restoreAllMocks(); localStorage.clear(); });

describe("floating clock", () => {
  it("accepts repeated number taps, delete, and presets without losing input", () => {
    render(<Clock />);
    for (const number of ["1", "2", "3", "4", "5", "6"]) {
      fireEvent.click(screen.getByRole("button", { name: number }));
    }
    expect(screen.getByLabelText("Countdown duration")).toHaveTextContent("12:34:56");
    fireEvent.click(screen.getByRole("button", { name: "Delete" }));
    expect(screen.getByLabelText("Countdown duration")).toHaveTextContent("01:23:45");
    fireEvent.click(screen.getByRole("button", { name: "5m" }));
    expect(screen.getByLabelText("Countdown duration")).toHaveTextContent("00:05:00");
  });

  it("lets Reset cancel a pending clock tap and lets Float reopen after closing", async () => {
    const external = document.implementation.createHTMLDocument();
    const popup = { document: external, close: vi.fn(), addEventListener: vi.fn() };
    const open = vi.spyOn(window, "open").mockReturnValue(popup as unknown as Window);
    render(<Clock />);
    fireEvent.click(screen.getByRole("button", { name: "5" }));
    fireEvent.click(screen.getByRole("button", { name: "Float" }));
    await screen.findByRole("button", { name: "Start" });
    const clock = external.body.querySelector('[role="button"]');
    if (!clock) throw new Error("Missing floating clock");
    vi.useFakeTimers();
    try {
      fireEvent(clock, new MouseEvent("click", { bubbles: true }));
      fireEvent.click(screen.getByRole("button", { name: "Reset" }));
      vi.advanceTimersByTime(300);
      expect(screen.getByRole("button", { name: "Start" })).toBeEnabled();
      expect(external.body.textContent).toBe("T-00:00:05.0");
    } finally { vi.useRealTimers(); }
    fireEvent.click(screen.getByRole("button", { name: "Close float" }));
    expect(popup.close).toHaveBeenCalledTimes(1);
    fireEvent.click(screen.getByRole("button", { name: "Float" }));
    await screen.findByRole("button", { name: "Start" });
    expect(open).toHaveBeenCalledTimes(2);
  });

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
    fireEvent(clock, new MouseEvent("click", { bubbles: true }));
    fireEvent(clock, new MouseEvent("click", { bubbles: true }));
    expect(external.body.textContent).toBe("T-00:00:05.0");
    expect(screen.getByRole("button", { name: "Start" })).toBeVisible();
  });
});