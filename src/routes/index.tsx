import { createFileRoute } from "@tanstack/react-router";
import { Clock } from "@/components/clock/Clock";

export const Route = createFileRoute("/")({
  head: () => ({
    meta: [
      { title: "T-Minus — Launch Countdown Clock" },
      { name: "description", content: "A floating, launch-style countdown clock that flips from T- to T+ at zero." },
      { property: "og:title", content: "T-Minus — Launch Countdown Clock" },
      { property: "og:description", content: "A floating, launch-style countdown clock that flips from T- to T+ at zero." },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary_large_image" },
    ],
  }),
  component: Clock,
});
