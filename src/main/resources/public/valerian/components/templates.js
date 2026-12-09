// Shared cockpit markup. Both entry points mount these exact view elements.

export const behaviourTemplate = `<div class="behaviour-state-board" data-testid="behaviour-state-board">
                <div class="behaviour-channel-strip" data-testid="behaviour-channel-strip">
                  <div id="behaviour_chip_speech" class="behaviour-chip is-inactive"
                    data-profile-behaviours="speech" data-testid="behaviour-chip-speech">
                    <i class="bi bi-chat-quote"></i><span>Speech</span>
                  </div>
                  <div id="behaviour_chip_gesture" class="behaviour-chip is-inactive"
                    data-profile-behaviours="nonVerbal.gesture" data-testid="behaviour-chip-gesture">
                    <i class="bi bi-hand-index-thumb"></i><span>Gesture</span>
                  </div>
                  <div id="behaviour_chip_face" class="behaviour-chip is-inactive"
                    data-profile-behaviours="nonVerbal.facialExpression" data-testid="behaviour-chip-face">
                    <i class="bi bi-emoji-smile"></i><span>Face</span>
                  </div>
                  <div id="behaviour_chip_gaze" class="behaviour-chip is-inactive"
                    data-profile-behaviours="nonVerbal.gaze" data-testid="behaviour-chip-gaze">
                    <i class="bi bi-eye"></i><span>Gaze</span>
                  </div>
                  <div id="behaviour_chip_motion" class="behaviour-chip is-inactive"
                    data-profile-behaviours="motion nonVerbal.motion" data-testid="behaviour-chip-motion">
                    <i class="bi bi-activity"></i><span>Motion</span>
                  </div>
                  <div id="behaviour_chip_display" class="behaviour-chip is-inactive"
                    data-profile-behaviours="display" data-testid="behaviour-chip-display">
                    <i class="bi bi-window"></i><span>Display</span>
                  </div>
                </div>

                <div class="embodiment-switch" role="group" aria-label="Behaviour view">
                  <button id="behaviour_details_view" class="btn btn-outline-ink btn-sm" type="button"
                    data-embodiment-mode="details" aria-pressed="true">Details</button>
                  <button id="behaviour_robot_view" class="btn btn-outline-ink btn-sm" type="button"
                    data-embodiment-mode="robot" aria-pressed="false">Robot</button>
                </div>
                <p id="embodiment_status" class="embodiment-status" role="status"></p>
                <div class="behaviour-visual-grid" data-testid="behaviour-visual-grid">
                  <section class="behaviour-visual-card behaviour-card-wide" data-profile-behaviours="speech"
                    data-behaviour-tone="speech">
                    <div class="behaviour-card-head">
                      <span class="behaviour-card-title">
                        <span class="behaviour-icon"><i class="bi bi-chat-quote"></i></span>
                        Speech
                      </span>
                    </div>
                    <div id="speech_preview" class="behaviour-speech-preview" data-testid="speech-preview">-</div>
                  </section>

                  <figure class="embodiment-panel mb-0" id="embodiment_panel" hidden>
                    <div class="embodiment-stage" id="embodiment_stage" data-testid="embodiment-stage">
                      <span class="embodiment-name" aria-hidden="true">VALERIAN</span>
                      <canvas id="embodiment_canvas" role="img" aria-label="Robot enacting the current behaviour plan"
                        aria-describedby="embodiment_summary"></canvas>
                    </div>
                    <figcaption id="embodiment_summary" class="embodiment-summary"></figcaption>
                    <div id="embodiment_display" class="embodiment-display" hidden></div>
                  </figure>

                  <section class="behaviour-visual-card" data-behaviour-detail data-profile-behaviours="nonVerbal.gesture"
                    data-behaviour-tone="gesture">
                    <div class="behaviour-card-head">
                      <span class="behaviour-card-title">
                        <span class="behaviour-icon"><i class="bi bi-hand-index-thumb"></i></span>
                        Gesture
                      </span>
                    </div>
                    <div id="gesture_stage" class="behaviour-gesture-stage" data-testid="gesture-stage">
                      <i id="gesture_icon" class="bi bi-dash-lg" data-testid="gesture-icon"></i>
                    </div>
                    <strong id="gesture_value" class="behaviour-card-value" data-testid="gesture-value">NONE</strong>
                    <div id="gesture_hint" class="behaviour-card-subvalue" data-testid="gesture-hint">No gesture</div>
                  </section>

                  <section class="behaviour-visual-card" data-behaviour-detail data-profile-behaviours="nonVerbal.facialExpression"
                    data-behaviour-tone="face">
                    <div class="behaviour-card-head">
                      <span class="behaviour-card-title">
                        <span class="behaviour-icon"><i class="bi bi-emoji-smile"></i></span>
                        Face
                      </span>
                      <span id="face_intensity_value" data-testid="face-intensity-value">0%</span>
                    </div>
                    <strong id="face_value" class="behaviour-card-value" data-testid="face-value">-</strong>
                    <div class="behaviour-meter-row">
                      <div class="behaviour-meter" aria-label="Face intensity">
                        <div id="face_intensity_meter" class="behaviour-meter-fill"
                          data-testid="face-intensity-meter"></div>
                      </div>
                    </div>
                  </section>

                  <section class="behaviour-visual-card" data-behaviour-detail data-profile-behaviours="nonVerbal.gaze"
                    data-behaviour-tone="gaze">
                    <div class="behaviour-card-head">
                      <span class="behaviour-card-title">
                        <span class="behaviour-icon"><i class="bi bi-eye"></i></span>
                        Gaze
                      </span>
                    </div>
                    <strong id="gaze_value" class="behaviour-card-value" data-testid="gaze-value">-</strong>
                    <div id="gaze_focus_value" class="behaviour-card-subvalue" data-testid="gaze-focus-value">Focus -</div>
                  </section>

                  <section class="behaviour-visual-card" data-behaviour-detail data-profile-behaviours="motion nonVerbal.motion"
                    data-behaviour-tone="motion">
                    <div class="behaviour-card-head">
                      <span class="behaviour-card-title">
                        <span class="behaviour-icon"><i class="bi bi-activity"></i></span>
                        Motion
                      </span>
                    </div>
                    <strong id="motion_value" class="behaviour-card-value" data-testid="motion-value">-</strong>
                    <div class="behaviour-meter-row">
                      <span class="metric-label">Energy</span>
                      <span id="motion_energy_value" data-testid="motion-energy-value">0%</span>
                    </div>
                    <div class="behaviour-meter" aria-label="Motion energy">
                      <div id="motion_energy_meter" class="behaviour-meter-fill"
                        data-testid="motion-energy-meter"></div>
                    </div>
                    <div class="behaviour-meter-row">
                      <span class="metric-label">Stillness</span>
                      <span id="motion_stillness_value" data-testid="motion-stillness-value">0%</span>
                    </div>
                    <div class="behaviour-meter" aria-label="Motion stillness">
                      <div id="motion_stillness_meter" class="behaviour-meter-fill"
                        data-testid="motion-stillness-meter"></div>
                    </div>
                  </section>

                  <section class="behaviour-visual-card" data-behaviour-detail data-profile-behaviours="display"
                    data-behaviour-tone="display">
                    <div class="behaviour-card-head">
                      <span class="behaviour-card-title">
                        <span class="behaviour-icon"><i class="bi bi-window"></i></span>
                        Display
                      </span>
                    </div>
                    <div class="behaviour-mini-grid">
                      <div class="behaviour-mini-state" data-profile-behaviours="motion.handSign display">
                        <span class="metric-label">Agent Sign</span>
                        <strong id="agent_sign_label" data-testid="agent-sign-label">-</strong>
                        <div id="agent_sign_visual" class="behaviour-card-subvalue"
                          data-testid="agent-sign-visual">-</div>
                      </div>
                      <div class="behaviour-mini-state" data-profile-observations="obs.hand.sign"
                        data-profile-behaviours="display">
                        <span class="metric-label">User Sign</span>
                        <strong id="user_sign_label" data-testid="user-sign-label">-</strong>
                        <div id="user_sign_visual" class="behaviour-card-subvalue" data-testid="user-sign-visual">-</div>
                      </div>
                      <div class="behaviour-mini-state">
                        <span class="metric-label">Round</span>
                        <strong id="round_value" data-testid="round-value">-</strong>
                      </div>
                      <div class="behaviour-mini-state">
                        <span class="metric-label">Winner</span>
                        <strong id="winner_value" data-testid="winner-value">-</strong>
                      </div>
                    </div>
                    <span class="metric-label">Display Details</span>
                    <pre id="display_value" class="behaviour-detail-block mb-0" data-testid="display-value">-</pre>
                  </section>

                  <section class="behaviour-visual-card behaviour-card-wide"
                    data-profile-behaviours="speech nonVerbal motion display" data-behaviour-tone="display">
                    <div class="behaviour-card-head">
                      <span class="behaviour-card-title">
                        <span class="behaviour-icon"><i class="bi bi-braces"></i></span>
                        Latest Behaviour Event
                      </span>
                    </div>
                    <div id="latest_behaviour_event" class="behaviour-detail-block"
                      data-testid="latest-behaviour-event">-</div>
                  </section>
                </div>
              </div>`;

export const interactionTemplate = `<div id="messages" class="message-list" data-testid="message-list"></div>
                  <div class="input-row mt-3">
                    <textarea id="text_input" class="form-control chat-input" rows="2"
                      placeholder="Text input" data-testid="text-input"></textarea>
                    <button id="send_text" class="btn btn-primary toolbar-button" type="button"
                      data-testid="send-text" title="Send">
                      <i class="bi bi-send-fill"></i>
                    </button>
                  </div>`;

export const cameraTemplate = `<div class="video-shell mb-3"
                data-profile-observations="obs.emotion.face obs.human.presence obs.social.grouping obs.social.context obs.hand.sign">
                <video id="camera_video" autoplay playsinline muted data-testid="camera-video"></video>
                <canvas id="overlay_canvas" data-testid="overlay-canvas"></canvas>
              </div>`;
