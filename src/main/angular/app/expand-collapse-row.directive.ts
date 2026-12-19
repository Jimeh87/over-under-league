import {
    Directive,
    EmbeddedViewRef,
    EventEmitter,
    HostListener,
    Input,
    Output,
    TemplateRef,
    ViewContainerRef
} from '@angular/core';

@Directive({
    selector: '[appExpandCollapseRow]'
})
export class ExpandCollapseRowDirective {

    @Input('appExpandCollapseRow') template?: TemplateRef<any>;
    @Input('appExpandCollapseRowContext') context!: any;
    @Output('appExpandCollapseRowExpanded') expandedChange = new EventEmitter<boolean>();

    private expanded: boolean = false;
    private expansionRowViewRef?: EmbeddedViewRef<any>;

    constructor(private viewContainer: ViewContainerRef) {
    }

    @HostListener('click')
    onClick(): void {
        if (this.expansionRowViewRef) {
            this.collapse();
        } else {
            this.expand();
        }
    }

    public collapse() {
        if (!this.expansionRowViewRef) {
            return;
        }

        this.expanded = false;
        this.expandedChanged();

        // Destroying the view (rather than removing its DOM nodes) lets Angular run the
        // template's animate.leave before the row disappears, and frees the view.
        this.expansionRowViewRef.destroy();
        this.expansionRowViewRef = undefined;
    }

    private expandedChanged() {
        this.expandedChange.emit(this.expanded);
    }

    public expand() {
        if (!this.template) {
            return;
        }
        if (this.expansionRowViewRef) {
            return;
        }

        this.expanded = true;
        this.expandedChanged();

        // The view container sits right after this row, so the expansion row renders beneath it.
        this.expansionRowViewRef = this.viewContainer.createEmbeddedView(this.template, this.context);
    }

    public isExpanded(): boolean {
        return this.expanded;
    }

}
