# Experimental RGSS render-only dialogue masking. Not installed in games yet.
# The caller must supply only explicitly identified dialogue windows.
module ForjaRgssDialogueMask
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
