# Experimental RGSS render-only dialogue masking. Not installed in games yet.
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
    candidates.uniq
  end

  # Explicit scene provider and visibility request; no automatic installation
  # or changes to the game's event/update loop.
  def self.render_scene(scene, hidden, message_class, window_class)
    return yield unless hidden
    windows = windows_for(scene, message_class, window_class)
    return yield if windows.empty?
    render(windows) { yield }
  end

  def self.render(windows)
    changed = []
    seen = {}
    begin
      windows.each do |window|
        next if window.nil? || seen[window.object_id]
        seen[window.object_id] = true
        next unless window.respond_to?(:visible) && window.respond_to?(:visible=)
        next if window.respond_to?(:disposed?) && window.disposed?
        next unless window.visible == true
        # Record before writing, so even a partially failing setter is restored.
        changed << window
        window.visible = false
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
