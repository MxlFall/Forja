# RGSS render-only dialogue masking; enabled by a session-local request.
# The caller must supply only explicitly identified dialogue windows.
module ForjaRgssDialogueMask
  # Use known stock dialogue references, not ObjectSpace or all visible windows.
  MESSAGE_CHILDREN = [:@choice_window, :@number_window, :@input_number_window,
    :@item_window, :@event_item_window, :@gold_window, :@name_window,
    :@name_box_window, :@choice_list_window, :@number_input_window].freeze
  def self.windows_for(scene, message_class, window_class)
    return [] unless scene && message_class.is_a?(Class) && window_class.is_a?(Class)
    message = scene.instance_variable_get(:@message_window)
    return [] unless message.is_a?(message_class) && message.is_a?(window_class)
    candidates = [message]
    MESSAGE_CHILDREN.each do |name|
      child = message.instance_variable_get(name)
      candidates << child if child.is_a?(window_class)
    end
    candidates.uniq(&:object_id)
  end

  # Explicit scene provider and visibility request; no automatic installation
  # or changes to the game's event/update loop.
  def self.render_scene(scene, hidden, message_class, window_class)
    return yield unless hidden
    windows = windows_for(scene, message_class, window_class)
    return yield if windows.empty?
    render(windows) { yield }
  end

  # Poll a private session flag at most ten times per second. No scanning
  # of game files, no per-frame disk access, and no scene inspection when off.
  def self.install(graphics, flag, clock = -> { Process.clock_gettime(Process::CLOCK_MONOTONIC) })
    return if graphics.singleton_class.ancestors.include?(GraphicsHook)
    @flag, @clock, @next_poll, @hidden = flag, clock, 0, false
    graphics.singleton_class.prepend(GraphicsHook)
  end

  def self.active?
    now = @clock.call
    if now >= @next_poll
      @next_poll = now + 0.1
      @hidden = File.file?(@flag)
    end
    @hidden
  rescue StandardError
    @hidden = false
  end

  def self.current_windows
    return [] unless active?
    scene = if defined?(::SceneManager) && ::SceneManager.respond_to?(:scene)
      ::SceneManager.scene
    else
      $scene
    end
    return [] unless defined?(::Window_Message) && defined?(::Window)
    windows_for(scene, ::Window_Message, ::Window)
  rescue StandardError
    []
  end

  module GraphicsHook
    def update(*args, &block)
      windows = ForjaRgssDialogueMask.current_windows
      return super(*args, &block) if windows.empty?
      ForjaRgssDialogueMask.render(windows) { super(*args, &block) }
    end
  end

  def self.render(windows)
    changed = []
    seen = {}
    begin
      windows.each do |window|
        next if window.nil? || seen[window.object_id]
        seen[window.object_id] = true
        begin
          next unless window.respond_to?(:visible) && window.respond_to?(:visible=)
          next if window.respond_to?(:disposed?) && window.disposed?
          next unless window.visible == true
          # Record before writing, so even a partially failing setter is restored.
          changed << window
          window.visible = false
        rescue StandardError
          # Unusual game-defined windows must not interrupt Graphics.update.
        end
      end
      yield
    ensure
      changed.reverse_each do |window|
        begin
          next if window.respond_to?(:disposed?) && window.disposed?
          window.visible = true
        rescue StandardError
          # A disposed/custom window must not prevent restoring other windows.
        end
      end
    end
  end
end
