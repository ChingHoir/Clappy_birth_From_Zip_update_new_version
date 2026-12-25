/**
 * Finds hand claps in a stream of microphone samples.
 *
 * A clap is a sudden jump in loudness made of noise. Voices and hums rise more slowly or are
 * too low, and the game's own beeps repeat at a fixed pitch, so both are ignored. The decision
 * is made about 20 ms after the clap starts, so the bird reacts right away.
 */
class ClapDetector {
  constructor(sampleRate) {
    this.rate = sampleRate;
    this.size = Math.round(sampleRate * .01); // 10 ms frames
    this.frame = new Float32Array(this.size);
    this.filled = 0;
    this.background = .004;
    this.previous = [1, 1]; // loudness of the last two frames; starts high to skip the mic's start-up pop
    this.onset = null;
    this.cooldown = 0;
    this.level = 0; // recent peak, for the on-screen meter
  }

  /** Feeds samples and returns the number of claps found in them. */
  feed(samples) {
    let claps = 0;
    for (const sample of samples) {
      this.frame[this.filled++] = sample;
      if (this.filled === this.size) {
        this.filled = 0;
        if (this.analyse()) claps++;
      }
    }
    return claps;
  }

  analyse() {
    const x = this.frame, n = this.size;
    let mean = 0, energy = 0, peak = 0, crossings = 0;
    for (let i = 0; i < n; i++) mean += x[i] / n;
    for (let i = 0; i < n; i++) {
      x[i] -= mean;
      energy += x[i] * x[i];
      peak = Math.max(peak, Math.abs(x[i]));
      if (i && (x[i] >= 0) !== (x[i - 1] >= 0)) crossings++;
    }
    const rms = Math.sqrt(energy / n);
    const crossingRate = crossings / n * this.rate;
    this.level = Math.max(peak, this.level * .93);

    let clap = false;
    if (this.onset) {
      // Second frame of a sudden sound: is it noise, or a voice / note?
      const loudEnough = Math.max(peak, this.onset.peak) >= .06;
      const rate = rms > this.onset.rms ? crossingRate : this.onset.crossingRate;
      clap = loudEnough && rate >= 1100 && this.tonality() < .8;
      this.onset = null;
      this.cooldown = clap ? 16 : 3; // a clap's echo must not count as another clap
    } else if (this.cooldown > 0) {
      this.cooldown--;
    } else if (rms >= .012 && rms >= this.background * 4 && rms >= Math.min(...this.previous) * 3) {
      this.onset = { rms, peak, crossingRate };
    } else {
      this.background = Math.max(.001, this.background * .95 + rms * .05);
    }
    this.previous = [this.previous[1], rms];
    return clap;
  }

  /** How strongly the frame repeats itself: near 1 for a note, low for noise. */
  tonality() {
    const x = this.frame, n = this.size;
    let best = 0;
    for (let lag = Math.round(this.rate * .0009); lag <= n / 2; lag++) {
      let xy = 0, xx = 0, yy = 0;
      for (let i = 0; i + lag < n; i++) {
        xy += x[i] * x[i + lag];
        xx += x[i] * x[i];
        yy += x[i + lag] * x[i + lag];
      }
      if (xx > 0 && yy > 0) best = Math.max(best, xy / Math.sqrt(xx * yy));
    }
    return best;
  }
}

if (typeof module !== "undefined") module.exports = ClapDetector;
